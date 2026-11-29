package dev.cdb.agent.wait

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response.Outcome
import java.util.concurrent.Semaphore

internal const val MAX_CONCURRENT_WAITS = 2

internal class WaitSlots(
    capacity: Int,
) {
    private val permits = Semaphore(capacity)
    private val slotsFull = Outcome.Failure(AgentError.Timeout("The agent is already serving $capacity waits"))

    fun runInSlot(wait: () -> Outcome): Outcome {
        if (!permits.tryAcquire()) return slotsFull
        try {
            return wait()
        } finally {
            permits.release()
        }
    }
}
