package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.io.PrintWriter
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord

private const val TEST_LEASE_MS = 1_000L
private const val READ_LIMIT = 100

class LogCaptureTest {
    private val outBytes = ByteArrayOutputStream()
    private val originalOut = PrintStream(outBytes, true, StandardCharsets.UTF_8)
    private val originalErr = PrintStream(ByteArrayOutputStream(), true, StandardCharsets.UTF_8)
    private val outSlot = FakeStreamSlot(originalOut)
    private val errSlot = FakeStreamSlot(originalErr)
    private val rootHandlers = FakeRootHandlers()
    private val previousHandler = Thread.UncaughtExceptionHandler { _, _ -> }
    private val defaultHandler = FakeDefaultHandlerSlot(previousHandler)
    private val timers = mutableListOf<FakeLeaseTimer>()

    @Test
    fun `installs nothing before the first read`() {
        captureWith()

        assertSame(originalOut, outSlot.get())
        assertSame(originalErr, errSlot.get())
        assertEquals(emptyList<Handler>(), rootHandlers.handlers)
        assertSame(previousHandler, defaultHandler.get())
        assertEquals(emptyList<FakeLeaseTimer>(), timers)
    }

    @Test
    fun `arms on the first read and says so`() {
        val capture = captureWith()

        val first = capture.read(after = 0, limit = READ_LIMIT)
        val second = capture.read(after = 0, limit = READ_LIMIT)

        assertEquals(listOf(true, false), listOf(first.isNewCapture, second.isNewCapture))
        assertNotSame(originalOut, outSlot.get())
        assertEquals(1, rootHandlers.handlers.size)
    }

    @Test
    fun `returns lines written after arming`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)

        outSlot.get().println("hello")
        val read = capture.read(after = 0, limit = READ_LIMIT)

        assertEquals(listOf(LogSource.STDOUT to "hello"), read.entries.map { entry -> entry.source to entry.message })
    }

    @Test
    fun `puts back the streams and handlers when the lease ends`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)

        timers.single().runLatestTask()

        assertSame(originalOut, outSlot.get())
        assertSame(originalErr, errSlot.get())
        assertEquals(emptyList<Handler>(), rootHandlers.handlers)
        assertSame(previousHandler, defaultHandler.get())
        assertTrue(timers.single().isShutdown)
    }

    @Test
    fun `leaves a stream the host replaced when the lease ends`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)
        val hostStream = PrintStream(ByteArrayOutputStream())
        outSlot.set(hostStream)

        timers.single().runLatestTask()

        assertSame(hostStream, outSlot.get())
    }

    @Test
    fun `stops recording through a tee the host wrapped`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)
        val hostWrapper = PrintStream(outSlot.get(), true, StandardCharsets.UTF_8)
        outSlot.set(hostWrapper)

        timers.single().runLatestTask()
        hostWrapper.println("after the lease")

        assertSame(hostWrapper, outSlot.get())
        assertEquals("after the lease${System.lineSeparator()}", outBytes.toString(StandardCharsets.UTF_8))
    }

    @Test
    fun `stops recording through handlers the host kept`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)
        val keptLogHandler = rootHandlers.handlers.single()
        val keptUncaughtHandler = checkNotNull(defaultHandler.get())
        val watchedValue = WatchedValue()
        val watchedError = WatchedError()

        timers.single().runLatestTask()
        keptLogHandler.publish(LogRecord(Level.WARNING, "{0}").apply { parameters = arrayOf(watchedValue) })
        keptUncaughtHandler.uncaughtException(Thread("t"), watchedError)

        assertFalse(watchedValue.wasRead)
        assertFalse(watchedError.wasPrinted)
    }

    @Test
    fun `leaves a default handler the host replaced when the lease ends`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)
        val hostHandler = Thread.UncaughtExceptionHandler { _, _ -> }
        defaultHandler.set(hostHandler)

        timers.single().runLatestTask()

        assertSame(hostHandler, defaultHandler.get())
    }

    @Test
    fun `renews the lease on each read`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)
        capture.read(after = 0, limit = READ_LIMIT)
        val timer = timers.single()

        timer.runTask(index = 0)
        val isArmedAfterFirstLease = outSlot.get() !== originalOut
        timer.runLatestTask()

        assertEquals(listOf(TEST_LEASE_MS, TEST_LEASE_MS), timer.delays)
        assertTrue(isArmedAfterFirstLease)
        assertSame(originalOut, outSlot.get())
    }

    @Test
    fun `arms afresh after the lease ended`() {
        val capture = captureWith()
        capture.read(after = 0, limit = READ_LIMIT)
        outSlot.get().println("before")
        timers.single().runLatestTask()

        val rearmed = capture.read(after = 0, limit = READ_LIMIT)
        outSlot.get().println("again")
        val read = capture.read(after = 0, limit = READ_LIMIT)

        assertTrue(rearmed.isNewCapture)
        assertEquals(listOf(1L to "again"), read.entries.map { entry -> entry.seq to entry.message })
    }

    @Test
    fun `carries on without logging when java util logging is missing`() {
        val capture = captureWith(rootHandlersSource = { throw NoClassDefFoundError("java/util/logging/Handler") })

        val first = capture.read(after = 0, limit = READ_LIMIT)
        outSlot.get().println("still recorded")
        val read = capture.read(after = 0, limit = READ_LIMIT)

        assertTrue(first.isNewCapture)
        assertEquals(listOf("still recorded"), read.entries.map { entry -> entry.message })
    }

    @Test
    fun `carries on without logging when the logging setup fails`() {
        val capture = captureWith(rootHandlersSource = { throw SecurityException("no logging control") })

        val first = capture.read(after = 0, limit = READ_LIMIT)
        outSlot.get().println("still recorded")
        val read = capture.read(after = 0, limit = READ_LIMIT)

        assertTrue(first.isNewCapture)
        assertEquals(listOf("still recorded"), read.entries.map { entry -> entry.message })
    }

    @Test
    fun `leaves the host as it was when arming fails`() {
        val failingErr = FakeStreamSlot(originalErr, failure = IllegalStateException("setErr refused"))
        val capture = captureWith(err = failingErr)

        val thrown = assertThrows(IllegalStateException::class.java) { capture.read(after = 0, limit = READ_LIMIT) }

        assertEquals("setErr refused", thrown.message)
        assertSame(originalOut, outSlot.get())
        assertSame(previousHandler, defaultHandler.get())
        assertEquals(emptyList<Handler>(), rootHandlers.handlers)
    }

    @Test
    fun `puts everything back when the lease cannot be scheduled`() {
        val capture = captureWith(scheduleFailure = IllegalStateException("no lease thread"))

        val thrown = assertThrows(IllegalStateException::class.java) { capture.read(after = 0, limit = READ_LIMIT) }

        assertEquals("no lease thread", thrown.message)
        assertSame(originalOut, outSlot.get())
        assertSame(originalErr, errSlot.get())
        assertEquals(emptyList<Handler>(), rootHandlers.handlers)
        assertSame(previousHandler, defaultHandler.get())
        assertTrue(timers.single().isShutdown)
    }

    private fun captureWith(
        err: StreamSlot = errSlot,
        rootHandlersSource: () -> RootHandlers = { rootHandlers },
        scheduleFailure: RuntimeException? = null,
    ): LogCapture {
        val slots = CaptureSlots(outSlot, err, rootHandlersSource, defaultHandler)
        val newTimer = { FakeLeaseTimer(scheduleFailure).also(timers::add) }
        return LogCapture(CaptureSetup(slots, newTimer, TEST_LEASE_MS) { Instant.EPOCH })
    }
}

private class WatchedValue : Number() {
    var wasRead = false
        private set

    override fun toByte(): Byte = read().toByte()

    override fun toShort(): Short = read().toShort()

    override fun toInt(): Int = read()

    override fun toLong(): Long = read().toLong()

    override fun toFloat(): Float = read().toFloat()

    override fun toDouble(): Double = read().toDouble()

    private fun read(): Int {
        wasRead = true
        return 0
    }
}

private class WatchedError : IllegalStateException("watched") {
    var wasPrinted = false
        private set

    override fun printStackTrace(writer: PrintWriter) {
        wasPrinted = true
        super.printStackTrace(writer)
    }
}

private class FakeStreamSlot(
    private var stream: PrintStream,
    private val failure: RuntimeException? = null,
) : StreamSlot {
    override fun get(): PrintStream = stream

    override fun set(stream: PrintStream) {
        if (failure != null) throw failure
        this.stream = stream
    }
}

private class FakeRootHandlers : RootHandlers {
    val handlers = mutableListOf<Handler>()

    override fun add(handler: Handler) {
        handlers.add(handler)
    }

    override fun remove(handler: Handler) {
        handlers.remove(handler)
    }
}

private class FakeDefaultHandlerSlot(
    private var handler: Thread.UncaughtExceptionHandler?,
) : DefaultHandlerSlot {
    override fun get(): Thread.UncaughtExceptionHandler? = handler

    override fun set(handler: Thread.UncaughtExceptionHandler?) {
        this.handler = handler
    }
}

private class FakeLeaseTimer(
    private val scheduleFailure: RuntimeException?,
) : LeaseTimer {
    private val tasks = mutableListOf<() -> Unit>()
    val delays = mutableListOf<Long>()
    var isShutdown = false
        private set

    override fun schedule(
        delayMs: Long,
        task: () -> Unit,
    ) {
        if (scheduleFailure != null) throw scheduleFailure
        delays.add(delayMs)
        tasks.add(task)
    }

    override fun cancel() = Unit

    override fun shutdown() {
        isShutdown = true
    }

    fun runTask(index: Int) = tasks[index]()

    fun runLatestTask() = tasks.last()()
}
