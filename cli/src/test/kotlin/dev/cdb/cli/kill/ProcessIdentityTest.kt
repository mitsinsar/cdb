package dev.cdb.cli.kill

import dev.cdb.cli.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.time.Instant

private const val AGENT_START = "2026-11-29T10:00:00Z"
private const val UNREADABLE_START = "yesterday"

class ProcessIdentityTest {
    private val portFile = samplePortFile(pid = 101, name = "Notes").copy(startedAt = AGENT_START)
    private val agentStart = Instant.parse(AGENT_START)
    private val agentNeverAnswers = { false }

    @Test
    fun `verifies a process that started just before its agent`() {
        val identity = verifyIdentity(portFile, agentStart.minusMillis(400), agentNeverAnswers)

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `verifies a process that started at the longest agent start delay`() {
        val identity = verifyIdentity(portFile, agentStart.minus(MAX_AGENT_START_DELAY), agentNeverAnswers)

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `rejects a process that started after the port file`() {
        val identity = verifyIdentity(portFile, agentStart.plusMillis(1), agentNeverAnswers)

        assertEquals(Identity.NotTheApp, identity)
    }

    @Test
    fun `rejects a process started long before the port file`() {
        val processStart = agentStart.minus(MAX_AGENT_START_DELAY).minusMillis(1)

        val identity = verifyIdentity(portFile, processStart, agentNeverAnswers)

        assertEquals(Identity.NotTheApp, identity)
    }

    @Test
    fun `does not ask the agent when the start time decides`() {
        var isAgentAsked = false

        verifyIdentity(portFile, agentStart.plusSeconds(1)) {
            isAgentAsked = true
            true
        }

        assertFalse(isAgentAsked)
    }

    @Test
    fun `falls back to asking the agent when the start time is unknown`() {
        val identity = verifyIdentity(portFile, processStart = null) { true }

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `falls back to asking the agent when the port file start time cannot be read`() {
        val unreadable = portFile.copy(startedAt = UNREADABLE_START)

        val identity = verifyIdentity(unreadable, agentStart) { true }

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `refuses when neither check works`() {
        val identity = verifyIdentity(portFile, processStart = null, agentNeverAnswers)

        assertEquals(Identity.Unverifiable, identity)
    }
}
