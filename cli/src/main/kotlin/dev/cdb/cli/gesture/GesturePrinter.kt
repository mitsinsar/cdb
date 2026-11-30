package dev.cdb.cli.gesture

import dev.cdb.cli.text.pointText
import dev.cdb.cli.text.summarize
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode

internal fun gestureText(
    verb: GestureVerb,
    node: UiNode?,
    target: TapTarget,
): String {
    if (node != null) return "${verb.pastTense} ${summarize(node)}"
    if (target !is TapTarget.At) return verb.pastTense
    return "${verb.pointLead} ${pointText(Point(target.x, target.y))}"
}
