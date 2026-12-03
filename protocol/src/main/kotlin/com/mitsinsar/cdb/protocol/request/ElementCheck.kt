package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.tree.NodeState

sealed interface ElementCheck {
    data object Exists : ElementCheck

    data object Gone : ElementCheck

    data class HasValue(
        val text: String,
        val match: TextMatch,
    ) : ElementCheck

    data class HasState(
        val state: NodeState,
        val isExpected: Boolean,
    ) : ElementCheck
}
