package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ScrollIntoViewText
import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.gesture.DOUBLE_TAP_KIND
import com.mitsinsar.cdb.cli.gesture.HOVER_KIND
import com.mitsinsar.cdb.cli.gesture.LONG_PRESSED
import com.mitsinsar.cdb.cli.gesture.PointerGestureAim
import com.mitsinsar.cdb.cli.gesture.PointerGestureKind
import com.mitsinsar.cdb.cli.gesture.RIGHT_CLICK_KIND
import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.gesture.TapTargetInput
import com.mitsinsar.cdb.cli.gesture.chooseTapDraft
import com.mitsinsar.cdb.cli.gesture.gestureText
import com.mitsinsar.cdb.cli.gesture.pointerResultNode
import com.mitsinsar.cdb.cli.gesture.pointerScrolledSteps
import com.mitsinsar.cdb.cli.input.targetWaitOrDefault
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.cli.unexpectedResult
import com.mitsinsar.cdb.mcp.tools.cdb.LongPressRequest
import com.mitsinsar.cdb.mcp.tools.cdb.PointerGestureRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_DEFAULT_MS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal fun doubleTapElement(
    request: PointerGestureRequest,
    runner: CommandRunner,
): ToolAnswer = pointerGesture(DOUBLE_TAP_KIND, request, runner)

internal fun rightClickElement(
    request: PointerGestureRequest,
    runner: CommandRunner,
): ToolAnswer = pointerGesture(RIGHT_CLICK_KIND, request, runner)

internal fun hoverElement(
    request: PointerGestureRequest,
    runner: CommandRunner,
): ToolAnswer = pointerGesture(HOVER_KIND, request, runner)

internal fun longPressElement(
    request: LongPressRequest,
    runner: CommandRunner,
): ToolAnswer =
    when (val choice = chooseGestureDraft(request.target)) {
        is TapDraftChoice.Chosen -> sendLongPress(request, choice.target, runner)
        is TapDraftChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

internal fun pointerGesture(
    kind: PointerGestureKind,
    request: PointerGestureRequest,
    runner: CommandRunner,
): ToolAnswer =
    when (val choice = chooseGestureDraft(request)) {
        is TapDraftChoice.Chosen -> sendPointerGesture(kind, ChosenGesture(request, choice.target), runner)
        is TapDraftChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

internal fun chooseGestureDraft(request: PointerGestureRequest): TapDraftChoice {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    return chooseTapDraft(TapTargetInput(selector, request.at, request.mark), TAP_PARAMETERS)
}

private fun sendLongPress(
    request: LongPressRequest,
    target: TargetDraft,
    runner: CommandRunner,
): ToolAnswer {
    val window = windowOf(request.target.window)
    val waitMs = targetWaitOrDefault(request.target.waitMs)
    val longPress =
        draftWith(
            target,
        ) { resolved ->
            Command.LongPress(
                resolved,
                window,
                request.holdMs ?: LONG_PRESS_DEFAULT_MS,
                waitMs,
                !request.target.noScroll,
            )
        }
    val outcome = runner.runIfSupported(request.target.app, longPress)
    return typedOutcomeOf<CommandResult.LongPressed>(outcome).toAnswer { answer ->
        val text = gestureText(LONG_PRESSED, answer.result.node, target)
        succeeded(
            ScrollIntoViewText.withScrolledSteps(text, answer.result.scrolledSteps),
            CommandResultCodec.encodeObject(answer.result),
        )
    }
}

private data class ChosenGesture(
    val request: PointerGestureRequest,
    val target: TargetDraft,
)

private fun sendPointerGesture(
    kind: PointerGestureKind,
    chosen: ChosenGesture,
    runner: CommandRunner,
): ToolAnswer {
    val (request, target) = chosen
    val draft =
        draftWith(
            target,
        ) { resolved ->
            kind.command(
                PointerGestureAim(
                    resolved,
                    windowOf(request.window),
                    targetWaitOrDefault(request.waitMs),
                    !request.noScroll,
                ),
            )
        }
    val outcome = kind.send(runner, request.app, draft)
    return typedOutcomeOf<CommandResult>(outcome).toAnswer { answer ->
        if (!kind.expectedResult.isInstance(answer.result)) return@toAnswer failedWith(unexpectedResult(answer.app))
        val text = gestureText(kind.verb, pointerResultNode(answer.result), target)
        succeeded(
            ScrollIntoViewText.withScrolledSteps(text, pointerScrolledSteps(answer.result)),
            CommandResultCodec.encodeObject(answer.result),
        )
    }
}
