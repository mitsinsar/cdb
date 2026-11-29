package dev.cdb.cli.kill

import dev.cdb.protocol.discovery.PortFile
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeParseException

private const val MAX_AGENT_START_DELAY_SECONDS = 60L

internal val MAX_AGENT_START_DELAY: Duration = Duration.ofSeconds(MAX_AGENT_START_DELAY_SECONDS)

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
    return identityByStart(processStart, agentStart)
}

private fun identityByStart(
    processStart: Instant,
    agentStart: Instant,
): Identity {
    if (processStart.isAfter(agentStart)) return Identity.NotTheApp
    if (processStart.isBefore(agentStart.minus(MAX_AGENT_START_DELAY))) return Identity.NotTheApp
    return Identity.Verified
}

private fun identityByAgent(agentProof: () -> Boolean): Identity =
    if (agentProof()) Identity.Verified else Identity.Unverifiable

private fun parseInstant(text: String): Instant? =
    try {
        Instant.parse(text)
    } catch (ignoredUnreadable: DateTimeParseException) {
        null
    }
