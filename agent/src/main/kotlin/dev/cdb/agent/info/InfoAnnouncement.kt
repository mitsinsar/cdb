package dev.cdb.agent.info

import dev.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import dev.cdb.protocol.request.FEATURE_SELECTOR_ROLE

internal val agentFeatures = listOf(FEATURE_SELECTOR_ROLE, FEATURE_SELECTOR_REGEX)

internal data class InfoAnnouncement(
    val agentVersion: String,
    val commands: List<String>,
    val features: List<String> = agentFeatures,
)
