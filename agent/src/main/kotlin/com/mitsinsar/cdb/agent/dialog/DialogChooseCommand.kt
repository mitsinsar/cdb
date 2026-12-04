package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.filedialog.FilesUpdate
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.window.DescribedWindow
import com.mitsinsar.cdb.agent.window.WindowHandle
import com.mitsinsar.cdb.agent.window.describeWindows
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.io.File

internal class DialogChooseCommand(
    private val edtRunner: EdtRunner,
    private val showing: () -> List<WindowHandle>,
    private val facts: PathFacts,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val request = command as Command.DialogChoose
        val readings = readPaths(request.paths, facts)
        return edtRunner.run { choose(request, readings) }.toOutcome(edtRunner.timeoutMessage) { outcome -> outcome }
    }

    private fun choose(
        request: Command.DialogChoose,
        readings: List<PathReading>,
    ): Outcome =
        when (val choice = chooseFileDialog(describeWindows(showing()), request.window)) {
            is FileDialogChoice.Chosen -> chooseIn(choice.window, readings)
            is FileDialogChoice.Miss -> Outcome.Failure(choice.toAgentError())
        }

    private fun chooseIn(
        window: DescribedWindow,
        readings: List<PathReading>,
    ): Outcome {
        val dialog =
            window.info.fileDialog
                ?: return Outcome.Failure(AgentError.NotFound(emptyList(), MissingSubject.FILE_DIALOG))
        val problem = AnswerPathCheck(dialog, window.info.title).problemWith(readings)
        if (problem != null) return Outcome.Failure(AgentError.BadRequest(problem))
        return answer(window, readings.map { reading -> reading.path })
    }

    private fun answer(
        window: DescribedWindow,
        paths: List<String>,
    ): Outcome {
        val update = answerAndFocusOwner(window, FileDialogAnswer.Chosen(paths.map { path -> File(path) }))
        return Outcome.Success(CommandResult.FileDialogChosen(window.info, paths, update == FilesUpdate.SET))
    }
}
