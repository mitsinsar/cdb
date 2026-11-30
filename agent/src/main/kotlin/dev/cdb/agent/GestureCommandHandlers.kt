package dev.cdb.agent

import dev.cdb.agent.input.DOUBLE_TAP_GESTURE
import dev.cdb.agent.input.DoubleTapCommand
import dev.cdb.agent.input.EdtTargetPointer
import dev.cdb.agent.input.HOVER_GESTURE
import dev.cdb.agent.input.HoverCommand
import dev.cdb.agent.input.RightClickCommand
import dev.cdb.agent.input.osName
import dev.cdb.agent.input.popupTriggerOf
import dev.cdb.agent.input.rightClickGesture
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.protocol.request.COMMAND_DOUBLE_TAP
import dev.cdb.protocol.request.COMMAND_HOVER
import dev.cdb.protocol.request.COMMAND_RIGHT_CLICK

internal fun gestureCommandHandlers(
    gate: UiStartGate,
    edtTargetPointer: Lazy<EdtTargetPointer>,
): Map<String, CommandHandler> =
    mapOf(
        COMMAND_RIGHT_CLICK to gate.guard(noWindowBeforeUiStart) { rightClickCommand(edtTargetPointer.value) },
        COMMAND_DOUBLE_TAP to
            gate.guard(noWindowBeforeUiStart) { DoubleTapCommand(edtTargetPointer.value, DOUBLE_TAP_GESTURE) },
        COMMAND_HOVER to gate.guard(noWindowBeforeUiStart) { HoverCommand(edtTargetPointer.value, HOVER_GESTURE) },
    )

private fun rightClickCommand(edtTargetPointer: EdtTargetPointer): RightClickCommand {
    val popupTrigger = popupTriggerOf(osName())
    return RightClickCommand(edtTargetPointer, rightClickGesture(popupTrigger))
}
