package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeParseException

private const val MAX_AGENT_START_DELAY_SECONDS = 60L
private const val CLOCK_SKEW_TOLERANCE_SECONDS = 5L

internal val MAX_AGENT_START_DELAY: Duration = Duration.ofSeconds(MAX_AGENT_START_DELAY_SECONDS)

internal val CLOCK_SKEW_TOLERANCE: Duration = Duration.ofSeconds(CLOCK_SKEW_TOLERANCE_SECONDS)

internal sealed interface Identity {
    data object Verified : Identity

    data object NotTheApp : Identity

    data object Unverifiable : Identity
}

internal fun verifyIdentity(
    portFile: PortFile,
    processStart: Instant?,
    agentProof: () -> Boolean,
): Identity {
    val agentStart = parseInstant(portFile.startedAt)
    if (processStart == null || agentStart == null) return identityByAgent(agentProof)
    if (processStart.isAfter(agentStart.plus(CLOCK_SKEW_TOLERANCE))) return identityAgainstStartTime(agentProof)
    // A wall clock set forward after the app started can make its start time read later than startedAt.
    if (processStart.isAfter(agentStart)) return identityByAgent(agentProof)
    if (startedTooLongBeforeAgent(portFile, processStart, agentStart)) return identityAgainstStartTime(agentProof)
    return Identity.Verified
}

// On Linux the JDK reads the boot time once per JVM and adds it to the kernel's start ticks, so in a
// long-running process (the MCP server) start times drift with the wall clock. Only the agent, which
// answers with this app's token, can overrule them.
private fun identityAgainstStartTime(agentProof: () -> Boolean): Identity =
    if (agentProof()) Identity.Verified else Identity.NotTheApp

private fun startedTooLongBeforeAgent(
    portFile: PortFile,
    processStart: Instant,
    agentStart: Instant,
): Boolean = !portFile.isAttached && processStart.isBefore(agentStart.minus(MAX_AGENT_START_DELAY))

private fun identityByAgent(agentProof: () -> Boolean): Identity =
    if (agentProof()) Identity.Verified else Identity.Unverifiable

private fun parseInstant(text: String): Instant? =
    try {
        Instant.parse(text)
    } catch (ignoredUnreadable: DateTimeParseException) {
        null
    }
