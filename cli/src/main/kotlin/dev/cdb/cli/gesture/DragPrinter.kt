package dev.cdb.cli.gesture

import dev.cdb.cli.DragText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.text.draftText
import dev.cdb.cli.text.summarize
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
    return draftText(target)
}
