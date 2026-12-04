package com.mitsinsar.cdb.cli.progress

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WaitProgressTest {
    private val written = mutableListOf<String>()
    private val host = FakeProgressHost()
    private val progress = WaitProgress({ elapsedMs -> "waiting ${elapsedMs}ms" }, written::add, host)

    @Test
    fun `draws on each tick, redraws over the last line and clears it before the result`() {
        progress.showWhile {
            host.tick(atMs = 1_000)
            host.tick(atMs = 12_000)
        }
        written.add("result")

        val cleared = "\r" + " ".repeat("waiting 12000ms".length) + "\r"
        val expected = listOf("\rwaiting 1000ms", "\rwaiting 12000ms", cleared, "result")
        assertEquals(expected, written)
    }

    @Test
    fun `writes nothing when the work ends before the first tick`() {
        val result = progress.showWhile { "done" }

        assertEquals(listOf<String>(), written)
        assertEquals("done", result)
    }

    @Test
    fun `clears the line and stops drawing when the cli is interrupted`() {
        progress.showWhile {
            host.tick(atMs = 1_000)
            host.interrupt()
            host.tick(atMs = 2_000)
        }

        val cleared = "\r" + " ".repeat("waiting 1000ms".length) + "\r"
        assertEquals(listOf("\rwaiting 1000ms", cleared), written)
    }

    @Test
    fun `removes its interrupt hook when the work ends`() {
        progress.showWhile { }

        assertEquals(true, host.isInterruptHookRemoved)
    }

    @Test
    fun `stops the ticks when the work ends`() {
        progress.showWhile { }

        assertEquals(true, host.isStopped)
    }
}

private class FakeProgressHost : ProgressHost {
    private var nowMs = 0L
    private var action: () -> Unit = {}
    private var interruptAction: () -> Unit = {}
    var isStopped = false
        private set
    var isInterruptHookRemoved = false
        private set

    override fun nowMs(): Long = nowMs

    override fun everySecond(action: () -> Unit): AutoCloseable {
        this.action = action
        return AutoCloseable { isStopped = true }
    }

    override fun onInterrupt(action: () -> Unit): AutoCloseable {
        interruptAction = action
        return AutoCloseable { isInterruptHookRemoved = true }
    }

    fun interrupt() {
        interruptAction()
    }

    fun tick(atMs: Long) {
        nowMs = atMs
        action()
    }
}
