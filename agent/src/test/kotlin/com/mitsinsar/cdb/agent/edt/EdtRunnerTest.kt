package com.mitsinsar.cdb.agent.edt

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.EventQueue
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.LockSupport

private const val SHORT_TIMEOUT_MS = 100L
private const val TEST_WAIT_MS = 5_000L
private const val COMMIT_WINDOW_MS = 500L
private const val STATE_POLL_NANOS = 1_000_000L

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
        val releaseBlock = CountDownLatch(1)
        val hasCommitted = CompletableFuture<Boolean>()
        val outcome = CompletableFuture<EdtOutcome<String>>()
        val caller =
            Thread {
                val committingRunner = EdtRunner(COMMIT_WINDOW_MS, System::nanoTime)
                outcome.complete(committingRunner.run { run -> commitThenAwait(run, hasCommitted, releaseBlock) })
            }

        caller.start()
        val committed = hasCommitted.get(TEST_WAIT_MS, TimeUnit.MILLISECONDS)
        val hasTimedOut = isAwaitingWithoutDeadline(caller)
        releaseBlock.countDown()

        assertTrue(committed)
        assertTrue(hasTimedOut)
        assertEquals(EdtOutcome.Done("posted"), outcome.get(TEST_WAIT_MS, TimeUnit.MILLISECONDS))
    }

    @Test
    fun `returns the value of a block that finishes in time`() {
        val outcome = EdtRunner(TEST_WAIT_MS, System::nanoTime).run { "done" }

        assertEquals(EdtOutcome.Done("done"), outcome)
    }

    private fun commitThenAwait(
        run: EdtRun,
        hasCommitted: CompletableFuture<Boolean>,
        releaseBlock: CountDownLatch,
    ): String {
        hasCommitted.complete(run.tryCommit())
        releaseBlock.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS)
        return "posted"
    }

    // The caller waits with a deadline (TIMED_WAITING) until the timeout fires; past it, a committed run is awaited
    // without one (WAITING). Seeing WAITING proves the timeout has fired without relying on how long anything takes.
    private fun isAwaitingWithoutDeadline(caller: Thread): Boolean {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TEST_WAIT_MS)
        while (caller.state != Thread.State.WAITING && System.nanoTime() < deadline) {
            LockSupport.parkNanos(STATE_POLL_NANOS)
        }
        return caller.state == Thread.State.WAITING
    }

    private fun awaitEdtIdle() {
        val idle = CompletableFuture<Unit>()
        EventQueue.invokeLater { idle.complete(Unit) }
        idle.get(TEST_WAIT_MS, TimeUnit.MILLISECONDS)
    }
}
