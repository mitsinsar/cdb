package dev.cdb.agent.wait

import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.tree.UiNode

internal fun pickMatch(
    matches: List<UiNode>,
    target: TapTarget,
): UiNode? = matches.getOrNull(indexOf(target) ?: 0)

internal fun indexOf(target: TapTarget): Int? =
    when (target) {
        is TapTarget.ByText -> target.index
        is TapTarget.ByTag -> target.index
        is TapTarget.At -> null
    }
