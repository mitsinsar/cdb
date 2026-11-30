package dev.cdb.cli.gesture

import dev.cdb.cli.DragText
import dev.cdb.cli.text.summarize
import dev.cdb.cli.text.targetText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.UiNode

internal fun draggedText(
    result: CommandResult.Dragged,
    drag: Command.Drag,
): String = DragText.dragged(endText(result.from, drag.from), endText(result.to, drag.to))

private fun endText(
    node: UiNode?,
    target: TapTarget,
): String = node?.let(::summarize) ?: targetText(target)
