package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandDraft
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.draftWithBoth
import com.mitsinsar.cdb.cli.gesture.DragEndFlags
import com.mitsinsar.cdb.cli.gesture.DragEnds
import com.mitsinsar.cdb.cli.gesture.DragPathCount
import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.gesture.chooseDragEnd
import com.mitsinsar.cdb.cli.gesture.dragPathProblem
import com.mitsinsar.cdb.cli.gesture.draggedText
import com.mitsinsar.cdb.cli.input.InputDraftChoice
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.chooseInputDraft
import com.mitsinsar.cdb.cli.input.targetWaitOrDefault
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.DragRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.tree.Point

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
            targetWaitOrDefault(request.from.waitMs),
            !request.from.noScroll,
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
