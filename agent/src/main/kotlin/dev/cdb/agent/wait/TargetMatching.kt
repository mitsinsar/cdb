package dev.cdb.agent.wait

import dev.cdb.agent.tree.closestMatches
import dev.cdb.agent.tree.closestTags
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

internal fun closestTo(
    snapshot: WaitSnapshot,
    target: TapTarget,
): List<String> =
    when (target) {
        is TapTarget.ByText -> closestMatches(snapshot.windows, target.text)
        is TapTarget.ByTag -> closestTags(snapshot.windows, target.tag)
        is TapTarget.At -> emptyList()
    }
