package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.input.DOUBLE_TAP_GESTURE
import com.mitsinsar.cdb.agent.input.DoubleTapCommand
import com.mitsinsar.cdb.agent.input.DragCommand
import com.mitsinsar.cdb.agent.input.DragSteps
import com.mitsinsar.cdb.agent.input.HOVER_GESTURE
import com.mitsinsar.cdb.agent.input.HeldPress
import com.mitsinsar.cdb.agent.input.HoverCommand
import com.mitsinsar.cdb.agent.input.InViewPointer
import com.mitsinsar.cdb.agent.input.LongPressCommand
import com.mitsinsar.cdb.agent.input.PointerEvents
import com.mitsinsar.cdb.agent.input.RightClickCommand
import com.mitsinsar.cdb.agent.input.ScrollCommand
import com.mitsinsar.cdb.agent.input.ScrollSightReader
import com.mitsinsar.cdb.agent.input.ScrollToCommand
import com.mitsinsar.cdb.agent.input.ScrollUntilCommand
import com.mitsinsar.cdb.agent.input.ScrollUntilLoop
import com.mitsinsar.cdb.agent.input.WheelSteps
import com.mitsinsar.cdb.agent.input.osName
import com.mitsinsar.cdb.agent.input.popupTriggerOf
import com.mitsinsar.cdb.agent.input.rightClickGesture
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.noWindowBeforeUiStart
import com.mitsinsar.cdb.protocol.request.COMMAND_DOUBLE_TAP
import com.mitsinsar.cdb.protocol.request.COMMAND_DRAG
import com.mitsinsar.cdb.protocol.request.COMMAND_HOVER
import com.mitsinsar.cdb.protocol.request.COMMAND_LONG_PRESS
import com.mitsinsar.cdb.protocol.request.COMMAND_RIGHT_CLICK
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL_TO
import com.mitsinsar.cdb.protocol.request.COMMAND_SCROLL_UNTIL
import java.util.concurrent.TimeUnit

internal fun gestureCommandHandlers(
    gate: UiStartGate,
    input: GestureInput,
): Map<String, CommandHandler> {
    val inViewPointer = input.inViewPointer
    return mapOf(
        COMMAND_RIGHT_CLICK to gate.guard(noWindowBeforeUiStart) { rightClickCommand(inViewPointer.value) },
        COMMAND_DOUBLE_TAP to
            gate.guard(noWindowBeforeUiStart) { DoubleTapCommand(inViewPointer.value, DOUBLE_TAP_GESTURE) },
        COMMAND_HOVER to gate.guard(noWindowBeforeUiStart) { HoverCommand(inViewPointer.value, HOVER_GESTURE) },
        COMMAND_LONG_PRESS to
            gate.guard(noWindowBeforeUiStart) { longPressCommand(inViewPointer.value, input.pointerEvents.value) },
        COMMAND_SCROLL to gate.guard(noWindowBeforeUiStart) { scrollCommand(input) },
        COMMAND_SCROLL_TO to gate.guard(noWindowBeforeUiStart) { scrollToCommand(input) },
        COMMAND_SCROLL_UNTIL to gate.guard(noWindowBeforeUiStart) { scrollUntilCommand(input) },
        COMMAND_DRAG to gate.guard(noWindowBeforeUiStart) { dragCommand(input) },
    )
}

private fun rightClickCommand(inViewPointer: InViewPointer): RightClickCommand {
    val popupTrigger = popupTriggerOf(osName())
    return RightClickCommand(inViewPointer, rightClickGesture(popupTrigger))
}

private fun scrollCommand(input: GestureInput): ScrollCommand =
    ScrollCommand(input.edtTargetPointer.value, wheelStepsOf(input))

private fun scrollUntilCommand(input: GestureInput): ScrollUntilCommand =
    ScrollUntilCommand(
        input.edtTargetPointer.value,
        ScrollUntilLoop(scrollSightReaderOf(input), wheelStepsOf(input), System::nanoTime),
        System::nanoTime,
    )

private fun scrollSightReaderOf(input: GestureInput): ScrollSightReader =
    ScrollSightReader(input.edtTreeReader.value, System::nanoTime, TimeUnit.NANOSECONDS::sleep)

private fun scrollToCommand(input: GestureInput): ScrollToCommand =
    ScrollToCommand(input.scrollIntoView.value, systemTargetWait())

private fun dragCommand(input: GestureInput): DragCommand =
    DragCommand(input.inViewPointer.value, DragSteps(input.pointerEvents.value, TimeUnit.MILLISECONDS::sleep))

private fun wheelStepsOf(input: GestureInput): WheelSteps =
    systemWheelSteps(input.pointerEvents.value, input.recompositionWait.value)

private fun longPressCommand(
    inViewPointer: InViewPointer,
    pointerEvents: PointerEvents,
): LongPressCommand = LongPressCommand(inViewPointer, HeldPress(pointerEvents, TimeUnit.MILLISECONDS::sleep))
