package dev.cdb.agent.check

import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.tree.UiNode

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
