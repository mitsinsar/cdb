package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.DragText
import com.mitsinsar.cdb.cli.ScrollIntoViewText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.text.draftText
import com.mitsinsar.cdb.cli.text.summarize
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun draggedText(
    result: CommandResult.Dragged,
    ends: DragEnds,
): String {
    val dragged = DragText.dragged(endText(result.from, ends.from), endText(result.to, ends.to))
    return ScrollIntoViewText.withScrolledSteps(dragged, result.scrolledSteps)
}

private fun endText(
    node: UiNode?,
    target: TargetDraft,
): String {
    if (node != null) return summarize(node)
    return draftText(target)
}
