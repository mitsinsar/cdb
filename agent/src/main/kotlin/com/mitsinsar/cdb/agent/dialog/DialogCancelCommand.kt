package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.window.WindowHandle
import com.mitsinsar.cdb.agent.window.describeWindows
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class DialogCancelCommand(
    private val edtRunner: EdtRunner,
    private val showing: () -> List<WindowHandle>,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val request = command as Command.DialogCancel
        return edtRunner.run { cancel(request) }.toOutcome(edtRunner.timeoutMessage) { outcome -> outcome }
    }

    private fun cancel(request: Command.DialogCancel): Outcome =
        when (val choice = chooseFileDialog(describeWindows(showing()), request.window)) {
            is FileDialogChoice.Chosen -> {
                choice.window.handle.answerFileDialog(FileDialogAnswer.Cancelled)
                focusOwnerOf(choice.window)
                Outcome.Success(CommandResult.FileDialogCancelled(choice.window.info))
            }

            is FileDialogChoice.Miss -> {
                Outcome.Failure(choice.toAgentError())
            }
        }
}
