package dev.cdb.agent

import dev.cdb.agent.input.DOUBLE_TAP_GESTURE
import dev.cdb.agent.input.DoubleTapCommand
import dev.cdb.agent.input.DragCommand
import dev.cdb.agent.input.DragSteps
import dev.cdb.agent.input.EdtTargetPointer
import dev.cdb.agent.input.HOVER_GESTURE
import dev.cdb.agent.input.HeldPress
import dev.cdb.agent.input.HoverCommand
import dev.cdb.agent.input.LongPressCommand
import dev.cdb.agent.input.PointerEvents
import dev.cdb.agent.input.RightClickCommand
import dev.cdb.agent.input.ScrollCommand
import dev.cdb.agent.input.ScrollUntilCommand
import dev.cdb.agent.input.ScrollUntilLoop
import dev.cdb.agent.input.WheelSteps
import dev.cdb.agent.input.osName
import dev.cdb.agent.input.popupTriggerOf
import dev.cdb.agent.input.rightClickGesture
import dev.cdb.agent.input.wheelRotationPerStep
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.protocol.request.COMMAND_DOUBLE_TAP
import dev.cdb.protocol.request.COMMAND_DRAG
import dev.cdb.protocol.request.COMMAND_HOVER
import dev.cdb.protocol.request.COMMAND_LONG_PRESS
import dev.cdb.protocol.request.COMMAND_RIGHT_CLICK
import dev.cdb.protocol.request.COMMAND_SCROLL
import dev.cdb.protocol.request.COMMAND_SCROLL_UNTIL
import java.util.concurrent.TimeUnit

internal fun gestureCommandHandlers(
    gate: UiStartGate,
    input: GestureInput,
): Map<String, CommandHandler> {
    val edtTargetPointer = input.edtTargetPointer
    return mapOf(
        COMMAND_RIGHT_CLICK to gate.guard(noWindowBeforeUiStart) { rightClickCommand(edtTargetPointer.value) },
        COMMAND_DOUBLE_TAP to
            gate.guard(noWindowBeforeUiStart) { DoubleTapCommand(edtTargetPointer.value, DOUBLE_TAP_GESTURE) },
        COMMAND_HOVER to gate.guard(noWindowBeforeUiStart) { HoverCommand(edtTargetPointer.value, HOVER_GESTURE) },
        COMMAND_LONG_PRESS to
            gate.guard(noWindowBeforeUiStart) { longPressCommand(edtTargetPointer.value, input.pointerEvents.value) },
        COMMAND_SCROLL to gate.guard(noWindowBeforeUiStart) { scrollCommand(input) },
        COMMAND_SCROLL_UNTIL to gate.guard(noWindowBeforeUiStart) { scrollUntilCommand(input) },
        COMMAND_DRAG to gate.guard(noWindowBeforeUiStart) { dragCommand(input) },
    )
}

private fun rightClickCommand(edtTargetPointer: EdtTargetPointer): RightClickCommand {
    val popupTrigger = popupTriggerOf(osName())
    return RightClickCommand(edtTargetPointer, rightClickGesture(popupTrigger))
}

private fun scrollCommand(input: GestureInput): ScrollCommand =
    ScrollCommand(input.edtTargetPointer.value, wheelStepsOf(input))

private fun scrollUntilCommand(input: GestureInput): ScrollUntilCommand =
    ScrollUntilCommand(
        input.edtTargetPointer.value,
        ScrollUntilLoop(input.edtTreeReader.value, wheelStepsOf(input), System::nanoTime),
        System::nanoTime,
    )

private fun dragCommand(input: GestureInput): DragCommand =
    DragCommand(input.edtTargetPointer.value, DragSteps(input.pointerEvents.value, TimeUnit.MILLISECONDS::sleep))

private fun wheelStepsOf(input: GestureInput): WheelSteps {
    val rotationPerStep = wheelRotationPerStep(osName())
    return WheelSteps(input.pointerEvents.value, input.recompositionWait.value, rotationPerStep)
}

private fun longPressCommand(
    edtTargetPointer: EdtTargetPointer,
    pointerEvents: PointerEvents,
): LongPressCommand = LongPressCommand(edtTargetPointer, HeldPress(pointerEvents, TimeUnit.MILLISECONDS::sleep))
