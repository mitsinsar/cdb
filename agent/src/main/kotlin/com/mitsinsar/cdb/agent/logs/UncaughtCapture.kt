package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogLevel
import com.mitsinsar.cdb.protocol.response.LogSource
import java.io.PrintStream
import java.time.Instant

private const val THREAD_DEATH_CLASS = "java.lang.ThreadDeath"

internal class UncaughtCapture(
    private val previous: Thread.UncaughtExceptionHandler?,
    sink: (CapturedLine) -> Unit,
    private val printTo: () -> PrintStream,
) : Thread.UncaughtExceptionHandler {
    @Volatile
    private var activeSink: ((CapturedLine) -> Unit)? = sink

    fun stopRecording() {
        activeSink = null
    }

    override fun uncaughtException(
        thread: Thread,
        error: Throwable,
    ) {
        try {
            record(thread, error)
        } finally {
            UncaughtPrinting.during { passOn(thread, error) }
        }
    }

    private fun record(
        thread: Thread,
        error: Throwable,
    ) {
        val sink = activeSink ?: return
        guardRecording { sink(uncaughtLine(thread, error)) }
    }

    private fun passOn(
        thread: Thread,
        error: Throwable,
    ) {
        val handler = previous ?: return printAsTheJdkDoes(thread, error)
        handler.uncaughtException(thread, error)
    }

    // The JDK's own default, from ThreadGroup.uncaughtException: calling the thread group from here would come
    // back to this handler and loop.
    private fun printAsTheJdkDoes(
        thread: Thread,
        error: Throwable,
    ) {
        if (error.javaClass.name == THREAD_DEATH_CLASS) return
        val stream = printTo()
        stream.print("${uncaughtHeader(thread)} ")
        error.printStackTrace(stream)
    }

    private fun uncaughtLine(
        thread: Thread,
        error: Throwable,
    ): CapturedLine =
        CapturedLine(
            time = Instant.now(),
            source = LogSource.UNCAUGHT,
            level = LogLevel.ERROR,
            thread = thread.name,
            logger = null,
            message = cappedMessage("${uncaughtHeader(thread)} $error"),
            stackTrace = stackTraceText(error),
        )

    private fun uncaughtHeader(thread: Thread): String = "Exception in thread \"${thread.name}\""
}
