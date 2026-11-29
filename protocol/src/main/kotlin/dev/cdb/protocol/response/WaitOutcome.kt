package dev.cdb.protocol.response

import dev.cdb.protocol.tree.UiNode

sealed interface WaitOutcome {
    data class Found(
        val node: UiNode,
    ) : WaitOutcome

    data object Gone : WaitOutcome

    data class Changed(
        val node: UiNode,
    ) : WaitOutcome

    data object Idle : WaitOutcome
}
