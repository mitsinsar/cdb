package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.gesture.DOUBLE_TAP_KIND
import dev.cdb.cli.gesture.HOVER_KIND
import dev.cdb.cli.gesture.LONG_PRESSED
import dev.cdb.cli.gesture.PointerGestureKind
import dev.cdb.cli.gesture.RIGHT_CLICK_KIND
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.gesture.chooseTapTarget
import dev.cdb.cli.gesture.gestureText
import dev.cdb.cli.gesture.pointerResultNode
import dev.cdb.cli.readyDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.cli.unexpectedResult
import dev.cdb.mcp.tools.cdb.LongPressRequest
import dev.cdb.mcp.tools.cdb.PointerGestureRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.LONG_PRESS_DEFAULT_MS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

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
    when (val choice = chooseGestureTarget(request.target)) {
        is TapTargetChoice.Chosen -> sendLongPress(request, choice.target, runner)
        is TapTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

internal fun pointerGesture(
    kind: PointerGestureKind,
    request: PointerGestureRequest,
    runner: CommandRunner,
): ToolAnswer =
    when (val choice = chooseGestureTarget(request)) {
        is TapTargetChoice.Chosen -> sendPointerGesture(kind, ChosenGesture(request, choice.target), runner)
        is TapTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

internal fun chooseGestureTarget(request: PointerGestureRequest): TapTargetChoice {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    return chooseTapTarget(selector, request.at, TAP_PARAMETERS)
}

private fun sendLongPress(
    request: LongPressRequest,
    target: TapTarget,
    runner: CommandRunner,
): ToolAnswer {
    val window = windowOf(request.target.window)
    val longPress = Command.LongPress(target, window, request.holdMs ?: LONG_PRESS_DEFAULT_MS)
    val outcome = runner.runIfSupported(request.target.app, longPress)
    return typedOutcomeOf<CommandResult.LongPressed>(outcome).toAnswer { answer ->
        val text = gestureText(LONG_PRESSED, answer.result.node, target)
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}

private data class ChosenGesture(
    val request: PointerGestureRequest,
    val target: TapTarget,
)

private fun sendPointerGesture(
    kind: PointerGestureKind,
    chosen: ChosenGesture,
    runner: CommandRunner,
): ToolAnswer {
    val (request, target) = chosen
    val outcome = kind.send(runner, request.app, readyDraft(kind.command(target, windowOf(request.window))))
    return typedOutcomeOf<CommandResult>(outcome).toAnswer { answer ->
        if (!kind.expectedResult.isInstance(answer.result)) return@toAnswer failedWith(unexpectedResult(answer.app))
        val text = gestureText(kind.verb, pointerResultNode(answer.result), target)
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}
