package dev.cdb.cli.gesture

import dev.cdb.cli.DragText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.text.numberedElementText
import dev.cdb.cli.text.summarize
import dev.cdb.cli.text.targetText
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.UiNode

internal fun draggedText(
    result: CommandResult.Dragged,
    ends: DragEnds,
): String = DragText.dragged(endText(result.from, ends.from), endText(result.to, ends.to))

private fun endText(
    node: UiNode?,
    target: TargetDraft,
): String {
    if (node != null) return summarize(node)
    return when (target) {
        is TargetDraft.Numbered -> numberedElementText(target.number)
        is TargetDraft.Given -> targetText(target.target)
    }
}
