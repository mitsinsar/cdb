package com.mitsinsar.cdb.agent.check

import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.UiNode

internal sealed interface CheckVerdict {
    data class Passed(
        val node: UiNode?,
    ) : CheckVerdict

    data class Failed(
        val node: UiNode,
    ) : CheckVerdict

    data class NotFound(
        val closest: List<String>,
    ) : CheckVerdict

    data class Ambiguous(
        val matches: List<UiNode>,
    ) : CheckVerdict

    data object Incomplete : CheckVerdict
}

internal data class CheckRequest(
    val target: TapTarget,
    val check: ElementCheck,
)
