package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration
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
    fun `rejects a process that started after the port file beyond the clock skew tolerance`() {
        val processStart = agentStart.plus(CLOCK_SKEW_TOLERANCE).plusMillis(1)

        val identity = verifyIdentity(portFile, processStart, agentNeverAnswers)

        assertEquals(Identity.NotTheApp, identity)
    }

    @Test
    fun `rejects a process started long before the port file`() {
        val processStart = agentStart.minus(MAX_AGENT_START_DELAY).minusMillis(1)

        val identity = verifyIdentity(portFile, processStart, agentNeverAnswers)

        assertEquals(Identity.NotTheApp, identity)
    }

    @Test
    fun `verifies a process that reads as started after the port file when the agent answers`() {
        val identity = verifyIdentity(portFile, agentStart.plus(CLOCK_SKEW_TOLERANCE).plusSeconds(1)) { true }

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `verifies a launched app that reads as started long before its agent when the agent answers`() {
        val identity = verifyIdentity(portFile, agentStart.minus(Duration.ofHours(3))) { true }

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `asks the agent when the process started after the port file within the clock skew tolerance`() {
        val identity = verifyIdentity(portFile, agentStart.plus(CLOCK_SKEW_TOLERANCE)) { true }

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `refuses a process just after the port file when the agent does not answer`() {
        val identity = verifyIdentity(portFile, agentStart.plusMillis(1), agentNeverAnswers)

        assertEquals(Identity.Unverifiable, identity)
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

    @Test
    fun `verifies an attached app that started long before its agent`() {
        val attached = portFile.copy(isAttached = true)

        val identity = verifyIdentity(attached, agentStart.minus(Duration.ofHours(3)), agentNeverAnswers)

        assertEquals(Identity.Verified, identity)
    }

    @Test
    fun `still finds a reused pid stale for an attached app`() {
        val attached = portFile.copy(isAttached = true)

        val identity = verifyIdentity(attached, agentStart.plus(Duration.ofMinutes(1)), agentNeverAnswers)

        assertEquals(Identity.NotTheApp, identity)
    }

    @Test
    fun `still finds a launched app that started long before its agent stale`() {
        val identity = verifyIdentity(portFile, agentStart.minus(Duration.ofHours(3)), agentNeverAnswers)

        assertEquals(Identity.NotTheApp, identity)
    }
}
