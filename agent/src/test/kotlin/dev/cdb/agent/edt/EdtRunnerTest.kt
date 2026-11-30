package dev.cdb.agent.edt

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.EventQueue
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val SHORT_TIMEOUT_MS = 100L
private const val TEST_WAIT_MS = 5_000L
private const val COMMITTED_BLOCK_MS = SHORT_TIMEOUT_MS * 3

class EdtRunnerTest {
    private val runner = EdtRunner(SHORT_TIMEOUT_MS, System::nanoTime)

    @Test
    fun `skips a block that has not started when the wait timed out`() {
        val releaseEdt = CountDownLatch(1)
        EventQueue.invokeLater { releaseEdt.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) }
        val hasRun = AtomicBoolean(false)

        val outcome = runner.run { hasRun.set(true) }
        releaseEdt.countDown()
        awaitEdtIdle()

        assertEquals(EdtOutcome.TimedOut, outcome)
        assertFalse(hasRun.get())
    }

    @Test
    fun `reports the run abandoned to a block still running after the timeout`() {
        val releaseBlock = CountDownLatch(1)
        val sawAbandoned = CompletableFuture<Boolean>()

        val outcome =
            runner.run { run ->
                releaseBlock.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS)
                sawAbandoned.complete(run.isAbandoned)
            }
        releaseBlock.countDown()

        assertEquals(EdtOutcome.TimedOut, outcome)
        assertTrue(sawAbandoned.get(TEST_WAIT_MS, TimeUnit.MILLISECONDS))
    }

    @Test
    fun `waits for a block that committed before the timeout`() {
        val outcome =
            runner.run { run ->
                run.tryCommit()
                Thread.sleep(COMMITTED_BLOCK_MS)
                "posted"
            }

        assertEquals(EdtOutcome.Done("posted"), outcome)
    }

    @Test
    fun `returns the value of a block that finishes in time`() {
        val outcome = EdtRunner(TEST_WAIT_MS, System::nanoTime).run { "done" }

        assertEquals(EdtOutcome.Done("done"), outcome)
    }

    private fun awaitEdtIdle() {
        val idle = CompletableFuture<Unit>()
        EventQueue.invokeLater { idle.complete(Unit) }
        idle.get(TEST_WAIT_MS, TimeUnit.MILLISECONDS)
    }
}
