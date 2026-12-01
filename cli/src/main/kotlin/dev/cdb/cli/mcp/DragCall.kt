package dev.cdb.cli.mcp

import dev.cdb.cli.CommandDraft
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.draftWithBoth
import dev.cdb.cli.gesture.DragEndFlags
import dev.cdb.cli.gesture.DragEnds
import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.gesture.chooseDragEnd
import dev.cdb.cli.gesture.draggedText
import dev.cdb.cli.input.InputTargetChoice
import dev.cdb.cli.input.chooseInputTarget
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.DragRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import dev.cdb.protocol.request.DRAG_DEFAULT_STEPS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun dragElement(
    request: DragRequest,
    runner: CommandRunner,
): ToolAnswer =
    when (val choice = chooseGestureTarget(request.from)) {
        is TapTargetChoice.Chosen -> dragTo(request, TargetDraft.Given(choice.target), runner)
        is TapTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

private fun dragTo(
    request: DragRequest,
    from: TargetDraft,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.to, request.toContains, request.toRegex, request.toTag, request.toRole, request.toIndex)
    return when (val element = chooseInputTarget(selector, DRAG_END_PARAMETERS.selector)) {
        is InputTargetChoice.Chosen -> dragToChosen(request, DragStart(from, element.target), runner)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(element.problem)
    }
}

private data class DragStart(
    val from: TargetDraft,
    val toElement: TapTarget?,
)

private fun dragToChosen(
    request: DragRequest,
    start: DragStart,
    runner: CommandRunner,
): ToolAnswer {
    val endFlags = DragEndFlags(start.toElement?.let(TargetDraft::Given), request.toAt)
    return when (val end = chooseDragEnd(endFlags, DRAG_END_PARAMETERS)) {
        is TapDraftChoice.Chosen -> sendDrag(request, DragEnds(start.from, end.target), runner)
        is TapDraftChoice.Invalid -> ToolAnswer.InvalidArguments(end.problem)
    }
}

private fun dragDraftOf(
    request: DragRequest,
    ends: DragEnds,
): CommandDraft =
    draftWithBoth(ends.from, ends.to) { from, to ->
        Command.Drag(
            from,
            to,
            windowOf(request.from.window),
            request.steps ?: DRAG_DEFAULT_STEPS,
            request.durationMs ?: DRAG_DEFAULT_DURATION_MS,
        )
    }

private fun sendDrag(
    request: DragRequest,
    ends: DragEnds,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.runIfSupported(request.from.app, dragDraftOf(request, ends))
    return typedOutcomeOf<CommandResult.Dragged>(outcome).toAnswer { answer ->
        succeeded(draggedText(answer.result, ends), CommandResultCodec.encodeObject(answer.result))
    }
}
