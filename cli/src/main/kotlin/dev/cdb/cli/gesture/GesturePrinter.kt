package dev.cdb.cli.gesture

import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.text.numberedElementText
import dev.cdb.cli.text.pointText
import dev.cdb.cli.text.summarize
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode

internal fun gestureText(
    verb: GestureVerb,
    node: UiNode?,
    target: TargetDraft,
): String {
    if (node != null) return actedOnText(verb, node)
    return when (target) {
        is TargetDraft.Given -> gestureText(verb, node = null, target = target.target)
        is TargetDraft.Numbered -> "${verb.pastTense} ${numberedElementText(target.number)}"
    }
}

internal fun gestureText(
    verb: GestureVerb,
    node: UiNode?,
    target: TapTarget,
): String {
    if (node != null) return actedOnText(verb, node)
    if (target !is TapTarget.At) return verb.pastTense
    return "${verb.pointLead} ${pointText(Point(target.x, target.y))}"
}

private fun actedOnText(
    verb: GestureVerb,
    node: UiNode,
): String = "${verb.pastTense} ${summarize(node)}"
