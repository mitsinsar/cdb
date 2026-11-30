package dev.cdb.agent

import dev.cdb.agent.input.EdtTargetPointer
import dev.cdb.agent.input.OS_NAME_PROPERTY
import dev.cdb.agent.input.RightClickCommand
import dev.cdb.agent.input.popupTriggerOf
import dev.cdb.agent.input.rightClickGesture
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.startup.UiStartGate
import dev.cdb.agent.startup.noWindowBeforeUiStart
import dev.cdb.protocol.request.COMMAND_RIGHT_CLICK

internal fun gestureCommandHandlers(
    gate: UiStartGate,
    edtTargetPointer: Lazy<EdtTargetPointer>,
): Map<String, CommandHandler> =
    mapOf(
        COMMAND_RIGHT_CLICK to gate.guard(noWindowBeforeUiStart) { rightClickCommand(edtTargetPointer.value) },
    )

private fun rightClickCommand(edtTargetPointer: EdtTargetPointer): RightClickCommand {
    val popupTrigger = popupTriggerOf(System.getProperty(OS_NAME_PROPERTY).orEmpty())
    return RightClickCommand(edtTargetPointer, rightClickGesture(popupTrigger))
}
