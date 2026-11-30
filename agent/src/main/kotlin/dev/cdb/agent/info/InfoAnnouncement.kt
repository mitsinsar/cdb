package dev.cdb.agent.info

import dev.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import dev.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import dev.cdb.protocol.request.FEATURE_SELECTOR_ROLE

internal val agentFeatures = listOf(FEATURE_SELECTOR_ROLE, FEATURE_SELECTOR_REGEX, FEATURE_ELEMENT_CHECKS)

internal data class InfoAnnouncement(
    val agentVersion: String,
    val commands: List<String>,
    val features: List<String> = agentFeatures,
)
