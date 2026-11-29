package dev.cdb.agent.wait

import dev.cdb.protocol.response.AgentError

internal const val IDLE_UNAVAILABLE_MESSAGE = "Idle detection isn't available for this Compose version"
private const val NO_EDT_NANOS = 0L

internal class IdleTracker(
    private val recomposerState: RecomposerState,
) : WaitChecker {
    private var lastReading: RecomposerReading? = null

    override fun check(): WaitCheck {
        val reading = recomposerState.read() ?: return WaitCheck.Failed(AgentError.BadRequest(IDLE_UNAVAILABLE_MESSAGE))
        val isIdle = isStillIdle(lastReading, reading)
        lastReading = reading
        return WaitCheck.IdleRead(isIdle, NO_EDT_NANOS)
    }
}

private fun isStillIdle(
    previous: RecomposerReading?,
    current: RecomposerReading,
): Boolean = current.isIdle && (previous == null || previous.changeCount == current.changeCount)
