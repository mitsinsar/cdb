package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.text.numberedElementText
import com.mitsinsar.cdb.cli.text.pointText
import com.mitsinsar.cdb.cli.text.summarize
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode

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
