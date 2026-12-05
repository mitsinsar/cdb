package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode

private const val MAX_NAME_LENGTH = 60
private const val CUT_MARK = "…"

internal fun textMatchNoteOf(
    command: Command,
    result: CommandResult,
): String? {
    val target = command.elementTarget() as? TapTarget.ByText ?: return null
    if (target.match != TextMatch.EXACT) return null
    val name = matchedNodeOf(result)?.name ?: return null
    if (name == target.text) return null
    return "Matched \"${target.text}\" to \"${shortened(name)}\""
}

private fun shortened(name: String): String =
    if (name.length <= MAX_NAME_LENGTH) name else name.take(MAX_NAME_LENGTH) + CUT_MARK

private fun matchedNodeOf(result: CommandResult): UiNode? =
    when (result) {
        is CommandResult.Matches -> result.nodes.firstOrNull()
        is CommandResult.Asserted -> result.node
        is CommandResult.Typed -> result.node
        is CommandResult.Pressed -> result.node
        is CommandResult.Pasted -> result.node
        is CommandResult.Scrolled -> result.container
        is CommandResult.ScrolledTo -> result.node
        else -> pointerNodeOf(result)
    }

private fun pointerNodeOf(result: CommandResult): UiNode? =
    when (result) {
        is CommandResult.Tapped -> result.node
        is CommandResult.DoubleTapped -> result.node
        is CommandResult.RightClicked -> result.node
        is CommandResult.Hovered -> result.node
        is CommandResult.LongPressed -> result.node
        else -> null
    }
