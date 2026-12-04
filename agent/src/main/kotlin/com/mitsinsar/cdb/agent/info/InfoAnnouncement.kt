package com.mitsinsar.cdb.agent.info

import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_ROLE
import com.mitsinsar.cdb.protocol.request.FEATURE_TARGET_WAIT

internal val agentFeatures =
    listOf(
        FEATURE_SELECTOR_ROLE,
        FEATURE_SELECTOR_REGEX,
        FEATURE_ELEMENT_CHECKS,
        FEATURE_SELECTOR_MARK,
        FEATURE_SCREENSHOT_TREE,
        FEATURE_CLEAR_FIELD,
        FEATURE_DRAG_VIA,
        FEATURE_TARGET_WAIT,
    )

internal data class InfoAnnouncement(
    val agentVersion: String,
    val commands: List<String>,
    val features: List<String> = agentFeatures,
)
