package dev.cdb.cli.wait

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
    fun `stops the ticks when the work ends`() {
        progress.showWhile { }

        assertEquals(true, host.isStopped)
    }
}

private class FakeProgressHost : ProgressHost {
    private var nowMs = 0L
    private var action: () -> Unit = {}
    var isStopped = false
        private set

    override fun nowMs(): Long = nowMs

    override fun everySecond(action: () -> Unit): AutoCloseable {
        this.action = action
        return AutoCloseable { isStopped = true }
    }

    fun tick(atMs: Long) {
        nowMs = atMs
        action()
    }
}
