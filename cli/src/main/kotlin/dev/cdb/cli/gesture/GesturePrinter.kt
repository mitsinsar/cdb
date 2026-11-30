package dev.cdb.cli.gesture

import dev.cdb.cli.text.pointText
import dev.cdb.cli.text.summarize
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode

private const val OVER = " over"

internal fun gestureText(
    pastTense: String,
    node: UiNode?,
    target: TapTarget,
): String {
    if (node != null) return "$pastTense ${summarize(node)}"
    if (target !is TapTarget.At) return pastTense
    return "${pointLead(pastTense)} ${pointText(Point(target.x, target.y))}"
}

private fun pointLead(pastTense: String): String {
    if (pastTense.endsWith(OVER)) return pastTense
    return "$pastTense at"
}
