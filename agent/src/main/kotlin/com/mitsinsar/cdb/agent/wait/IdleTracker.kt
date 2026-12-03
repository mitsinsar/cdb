package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.response.AgentError

internal const val IDLE_UNAVAILABLE_MESSAGE = "Idle detection isn't available for this Compose version"
private const val NO_EDT_NANOS = 0L

internal class IdleTracker(
    private val recomposerState: RecomposerState,
) : WaitChecker {
    private var lastReading: RecomposerReading? = null

    override fun check(): WaitCheck =
        when (val read = recomposerState.read()) {
            is RecomposerRead.Read -> idleReadOf(read.reading)
            RecomposerRead.NoComposeYet -> WaitCheck.ComposeNotSeen
            is RecomposerRead.UiThreadTimedOut -> WaitCheck.Failed(AgentError.Timeout(read.message))
            RecomposerRead.Unavailable -> WaitCheck.Failed(AgentError.BadRequest(IDLE_UNAVAILABLE_MESSAGE))
        }

    private fun idleReadOf(reading: RecomposerReading): WaitCheck {
        val isIdle = isStillIdle(lastReading, reading)
        lastReading = reading
        return WaitCheck.IdleRead(isIdle, NO_EDT_NANOS)
    }
}

private fun isStillIdle(
    previous: RecomposerReading?,
    current: RecomposerReading,
): Boolean = current.isIdle && (previous == null || previous.changeCount == current.changeCount)
