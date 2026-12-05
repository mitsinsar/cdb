package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.UiNode

internal data class ReadNode(
    val node: UiNode,
    val hasComposeCheckState: Boolean,
)
