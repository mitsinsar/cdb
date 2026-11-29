package dev.cdb.agent.input

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.protocol.request.Command

internal class EdtTargetClicker(
    private val edtRunner: EdtRunner,
    private val targetClicker: TargetClicker,
) {
    val timeoutMessage: String get() = edtRunner.timeoutMessage

    fun click(tap: Command.Tap): EdtOutcome<TargetClick> = edtRunner.run { run -> targetClicker.click(tap, run) }
}
