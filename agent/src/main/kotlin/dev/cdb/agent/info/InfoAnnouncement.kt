package dev.cdb.agent.info

import dev.cdb.protocol.request.FEATURE_CLEAR_FIELD
import dev.cdb.protocol.request.FEATURE_DRAG_VIA
import dev.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import dev.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import dev.cdb.protocol.request.FEATURE_SELECTOR_MARK
import dev.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import dev.cdb.protocol.request.FEATURE_SELECTOR_ROLE

internal val agentFeatures =
    listOf(
        FEATURE_SELECTOR_ROLE,
        FEATURE_SELECTOR_REGEX,
        FEATURE_ELEMENT_CHECKS,
        FEATURE_SELECTOR_MARK,
        FEATURE_SCREENSHOT_TREE,
        FEATURE_CLEAR_FIELD,
        FEATURE_DRAG_VIA,
    )

internal data class InfoAnnouncement(
    val agentVersion: String,
    val commands: List<String>,
    val features: List<String> = agentFeatures,
)
