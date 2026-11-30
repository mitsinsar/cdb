package dev.cdb.agent.wait

import dev.cdb.agent.tree.indexOf
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.tree.UiNode

internal fun pickMatch(
    matches: List<UiNode>,
    target: TapTarget,
): UiNode? = matches.getOrNull(indexOf(target) ?: 0)
