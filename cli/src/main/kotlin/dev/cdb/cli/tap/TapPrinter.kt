package dev.cdb.cli.tap

import dev.cdb.cli.text.pointText
import dev.cdb.cli.text.summarize
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.Point

private const val TAPPED = "Tapped"

internal fun tappedText(
    result: CommandResult.Tapped,
    target: TapTarget,
): String {
    val node = result.node ?: return tappedWithoutNode(target)
    return "$TAPPED ${summarize(node)}"
}

private fun tappedWithoutNode(target: TapTarget): String {
    if (target !is TapTarget.At) return TAPPED
    return "$TAPPED at ${pointText(Point(target.x, target.y))}"
}
