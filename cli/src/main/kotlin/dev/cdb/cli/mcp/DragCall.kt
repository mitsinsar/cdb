package dev.cdb.cli.mcp

import dev.cdb.cli.CommandDraft
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.draftWithBoth
import dev.cdb.cli.gesture.DragEndFlags
import dev.cdb.cli.gesture.DragEnds
import dev.cdb.cli.gesture.DragPathCount
import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.gesture.chooseDragEnd
import dev.cdb.cli.gesture.dragPathProblem
import dev.cdb.cli.gesture.draggedText
import dev.cdb.cli.input.InputDraftChoice
import dev.cdb.cli.input.InputTargetInput
import dev.cdb.cli.input.chooseInputDraft
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.DragRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import dev.cdb.protocol.request.DRAG_DEFAULT_STEPS
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.tree.Point

internal fun dragElement(
    request: DragRequest,
    runner: CommandRunner,
): ToolAnswer {
    val steps = request.steps ?: DRAG_DEFAULT_STEPS
    dragPathProblem(DragPathCount(steps, request.via.size), DRAG_PATH_PARAMETERS)?.let { problem ->
        return ToolAnswer.InvalidArguments(problem)
    }
    return when (val choice = chooseGestureDraft(request.from)) {
        is TapDraftChoice.Chosen -> dragTo(request, choice.target, runner)
        is TapDraftChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun dragTo(
    request: DragRequest,
    from: TargetDraft,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.to, request.toContains, request.toRegex, request.toTag, request.toRole, request.toIndex)
    val input = InputTargetInput(selector, request.toMark)
    return when (val element = chooseInputDraft(input, DRAG_END_ELEMENT_PARAMETERS)) {
        is InputDraftChoice.Chosen -> dragToChosen(request, DragStart(from, element.target), runner)
        is InputDraftChoice.Invalid -> ToolAnswer.InvalidArguments(element.problem)
    }
}

private data class DragStart(
    val from: TargetDraft,
    val toElement: TargetDraft?,
)

private fun dragToChosen(
    request: DragRequest,
    start: DragStart,
    runner: CommandRunner,
): ToolAnswer =
    when (val end = chooseDragEnd(DragEndFlags(start.toElement, request.toAt), DRAG_END_PARAMETERS)) {
        is TapDraftChoice.Chosen -> sendDrag(request, DragEnds(start.from, end.target), runner)
        is TapDraftChoice.Invalid -> ToolAnswer.InvalidArguments(end.problem)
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
            request.via.map { point -> Point(point.x, point.y) },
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
