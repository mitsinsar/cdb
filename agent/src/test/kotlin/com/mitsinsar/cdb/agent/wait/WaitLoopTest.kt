package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class WaitLoopTest {
    private val clock = FakeWaitClock()
    private val loop = WaitLoop(clock, clock::sleep)
    private val appearsSaved = WaitCondition.Appears(textTarget("Saved"))

    private fun checksOf(vararg checks: WaitCheck): () -> WaitCheck {
        val remaining = checks.toMutableList()
        return { if (remaining.size > 1) remaining.removeAt(0) else remaining.first() }
    }

    private fun read(
        vararg names: String,
        isComplete: Boolean = true,
        edtNanos: Long = 0L,
    ) = WaitCheck.Read(snapshotOf(*names, isComplete = isComplete, edtNanos = edtNanos))

    private fun run(
        request: WaitRequest,
        check: () -> WaitCheck,
    ): Outcome = (loop.run(request, check, isCancelled = { false }) as WaitResult.Answered).outcome

    @Test
    fun `finds an element that appears on the third check`() {
        val outcome = run(requestOf(appearsSaved), checksOf(read("A"), read("B"), read("Saved")))

        val found = Outcome.Success(CommandResult.Waited(WaitOutcome.Found(namedNode("Saved"))))
        assertEquals(found, outcome)
        assertEquals(2, clock.sleeps.size)
    }

    @Test
    fun `does not call an element gone in a cut-short tree`() {
        val request = requestOf(WaitCondition.Gone(textTarget("Saved")))

        val outcome = run(request, checksOf(read("A", isComplete = false)))

        assertInstanceOf(AgentError.Timeout::class.java, (outcome as Outcome.Failure).error)
    }

    @Test
    fun `calls an element gone when a complete tree has no match`() {
        val request = requestOf(WaitCondition.Gone(textTarget("Saved")))

        val outcome = run(request, checksOf(read("Saved"), read("A")))

        assertEquals(Outcome.Success(CommandResult.Waited(WaitOutcome.Gone)), outcome)
    }

    @Test
    fun `reports a change of value but not of bounds`() {
        val request = requestOf(WaitCondition.Changes(textTarget("Saved")))
        val original = namedNode("Saved")
        val moved = original.copy(bounds = original.bounds.copy(x = 9.0))
        val edited = moved.copy(value = "new")
        val checks = listOf(original, moved, edited).map { node -> windowCheck(node) }

        val outcome = run(request, checksOf(*checks.toTypedArray()))

        assertEquals(Outcome.Success(CommandResult.Waited(WaitOutcome.Changed(edited))), outcome)
        assertEquals(2, clock.sleeps.size)
    }

    @Test
    fun `keeps waiting when the timeout is too long to add to the clock`() {
        clock.nanos = 1L
        val request = requestOf(appearsSaved).copy(timeoutNanos = Long.MAX_VALUE)

        val outcome = run(request, checksOf(read("A"), read("Saved")))

        assertEquals(Outcome.Success(CommandResult.Waited(WaitOutcome.Found(namedNode("Saved")))), outcome)
    }

    private fun windowCheck(node: UiNode) =
        WaitCheck.Read(WaitSnapshot(listOf(windowOf(node)), isComplete = true, edtNanos = 0L))

    @Test
    fun `fails at once when the element to watch for changes does not exist`() {
        val request = requestOf(WaitCondition.Changes(textTarget("Saved")))

        val outcome = run(request, checksOf(read("Savd")))

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("Savd"))), outcome)
        assertEquals(emptyList<Long>(), clock.sleeps)
    }

    @Test
    fun `fails with ambiguous when several elements match for changes`() {
        val request = requestOf(WaitCondition.Changes(textTarget("Saved")))

        val outcome = run(request, checksOf(read("Saved", "Saved")))

        assertInstanceOf(AgentError.Ambiguous::class.java, (outcome as Outcome.Failure).error)
    }

    @Test
    fun `times out with the closest names seen last`() {
        val outcome = run(requestOf(appearsSaved), checksOf(read("Other"), read("Savd")))

        val timeout = (outcome as Outcome.Failure).error as AgentError.Timeout
        assertEquals(listOf("Savd"), timeout.closest)
        assertEquals("Timed out after 1.0s waiting for \"Saved\" to appear", timeout.message)
    }

    @Test
    fun `marks a timeout as an expired wait when its deadline passes`() {
        val outcome = run(requestOf(appearsSaved), checksOf(read("Other")))

        val timeout = (outcome as Outcome.Failure).error as AgentError.Timeout
        assertEquals(true, timeout.isWaitExpired)
    }

    @Test
    fun `does not mark a timeout a check reports as an expired wait`() {
        val stuck = AgentError.Timeout("The UI thread did not answer")

        val outcome = run(requestOf(appearsSaved), checksOf(WaitCheck.Failed(stuck)))

        assertEquals(false, ((outcome as Outcome.Failure).error as AgentError.Timeout).isWaitExpired)
    }

    @Test
    fun `waits at least four times the last ui thread time between checks`() {
        run(requestOf(appearsSaved, pollMillis = 100L), checksOf(read("A", edtNanos = 50 * MILLIS), read("Saved")))

        assertEquals(listOf(200 * MILLIS), clock.sleeps)
    }

    @Test
    fun `keeps waiting while the ui has not started`() {
        val outcome =
            run(requestOf(appearsSaved), checksOf(WaitCheck.UiNotStarted, WaitCheck.UiNotStarted, read("Saved")))

        assertInstanceOf(Outcome.Success::class.java, outcome)
        assertEquals(2, clock.sleeps.size)
    }

    private fun countingChecks(onCheck: () -> Unit): () -> WaitCheck =
        {
            onCheck()
            read("A")
        }

    @Test
    fun `stops when the caller cancels`() {
        var checks = 0
        val result = loop.run(requestOf(appearsSaved), countingChecks { checks++ }, isCancelled = { checks >= 2 })

        assertEquals(WaitResult.Cancelled, result)
        assertEquals(2, checks)
    }

    @Test
    fun `does not sleep past the deadline`() {
        run(requestOf(appearsSaved, timeoutMillis = 150L, pollMillis = 100L), checksOf(read("A")))

        assertEquals(listOf(100 * MILLIS, 50 * MILLIS), clock.sleeps)
    }

    @Test
    fun `reaches idle once the app has been idle for the quiet period`() {
        val request = requestOf(WaitCondition.Idle, pollMillis = 100L).copy(quietForNanos = 200 * MILLIS)
        val busyThenIdle = checksOf(WaitCheck.IdleRead(false, 0L), WaitCheck.IdleRead(true, 0L))

        val outcome = run(request, busyThenIdle)

        assertEquals(Outcome.Success(CommandResult.Waited(WaitOutcome.Idle)), outcome)
        assertEquals(3, clock.sleeps.size)
    }

    @Test
    fun `restarts the quiet period when the app turns busy in between`() {
        val request = requestOf(WaitCondition.Idle, pollMillis = 100L).copy(quietForNanos = 200 * MILLIS)
        val idle = WaitCheck.IdleRead(true, 0L)
        val idleBusyIdle = checksOf(idle, idle, WaitCheck.IdleRead(false, 0L), idle)

        val outcome = run(request, idleBusyIdle)

        assertEquals(Outcome.Success(CommandResult.Waited(WaitOutcome.Idle)), outcome)
        assertEquals(500 * MILLIS, clock.nanos)
    }

    @Test
    fun `says something is busy when idle times out`() {
        val outcome = run(requestOf(WaitCondition.Idle), checksOf(WaitCheck.IdleRead(false, 0L)))

        val timeout = (outcome as Outcome.Failure).error as AgentError.Timeout
        assertEquals(BUSY_MESSAGE, timeout.busy)
    }

    @Test
    fun `fails with the error a check reports`() {
        val error = AgentError.BadRequest("nope")

        val outcome = run(requestOf(appearsSaved), checksOf(WaitCheck.Failed(error)))

        assertEquals(Outcome.Failure(error), outcome)
    }
}
