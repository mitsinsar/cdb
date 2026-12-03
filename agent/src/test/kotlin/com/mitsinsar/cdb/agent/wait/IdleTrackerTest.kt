package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class IdleTrackerTest {
    private val clock = FakeWaitClock()
    private val loop = WaitLoop(clock, clock::sleep)
    private val idleRequest = requestOf(WaitCondition.Idle, pollMillis = 100L).copy(quietForNanos = 200 * MILLIS)
    private val reachedIdle = WaitResult.Answered(Outcome.Success(CommandResult.Waited(WaitOutcome.Idle)))

    private fun readingsOf(vararg readings: RecomposerReading): RecomposerState =
        readsOf(*readings.map { reading -> RecomposerRead.Read(reading) }.toTypedArray())

    private fun readsOf(vararg readings: RecomposerRead): RecomposerState {
        val remaining = readings.toMutableList()
        return RecomposerState { if (remaining.size > 1) remaining.removeAt(0) else remaining.first() }
    }

    private fun waitForIdle(recomposerState: RecomposerState): WaitResult =
        loop.run(idleRequest, IdleTracker(recomposerState)::check, isCancelled = { false })

    @Test
    fun `reports idle only after the change count stays still for the quiet period`() {
        val result = waitForIdle(readingsOf(idleAt(1), idleAt(2), idleAt(2)))

        assertEquals(reachedIdle, result)
        assertEquals(400 * MILLIS, clock.nanos)
    }

    @Test
    fun `counts an app with no running recomposer as idle`() {
        val result = waitForIdle(readingsOf(combinedReading(emptyList())))

        assertEquals(reachedIdle, result)
    }

    @Test
    fun `stays busy while a recomposer has pending work`() {
        val result = waitForIdle(readingsOf(combinedReading(listOf(idleAt(1), RecomposerReading(1, isIdle = false)))))

        val timeout = ((result as WaitResult.Answered).outcome as Outcome.Failure).error as AgentError.Timeout
        assertEquals(BUSY_MESSAGE, timeout.busy)
    }

    @Test
    fun `refuses idle when the recomposers cannot be read`() {
        val result = waitForIdle(readsOf(RecomposerRead.Unavailable))

        assertEquals(WaitResult.Answered(Outcome.Failure(AgentError.BadRequest(IDLE_UNAVAILABLE_MESSAGE))), result)
    }

    @Test
    fun `keeps waiting while no compose window has appeared`() {
        val result = waitForIdle(readsOf(RecomposerRead.NoComposeYet, RecomposerRead.Read(idleAt(1))))

        assertEquals(reachedIdle, result)
    }

    @Test
    fun `says no compose window has appeared when idle times out before one does`() {
        val result = waitForIdle(readsOf(RecomposerRead.NoComposeYet))

        val timeout = ((result as WaitResult.Answered).outcome as Outcome.Failure).error as AgentError.Timeout
        assertEquals(NO_COMPOSE_MESSAGE, timeout.busy)
    }

    private fun idleAt(changeCount: Long) = RecomposerReading(changeCount, isIdle = true)

    @Test
    fun `ends the wait with the ui thread timeout when the search for a compose window times out`() {
        val message = "The app's UI thread did not answer within 5000 ms"

        val result = waitForIdle(readsOf(RecomposerRead.UiThreadTimedOut(message)))

        assertEquals(WaitResult.Answered(Outcome.Failure(AgentError.Timeout(message))), result)
    }
}
