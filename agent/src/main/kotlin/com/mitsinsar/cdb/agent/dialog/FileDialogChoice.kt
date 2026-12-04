package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.window.DescribedWindow
import com.mitsinsar.cdb.agent.window.WindowChoice
import com.mitsinsar.cdb.agent.window.chooseWindow
import com.mitsinsar.cdb.agent.window.toAgentError
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.WindowInfo

internal sealed interface FileDialogChoice {
    data class Chosen(
        val window: DescribedWindow,
        val dialog: FileDialogInfo,
    ) : FileDialogChoice

    sealed interface Miss : FileDialogChoice

    data class NoFileDialog(
        val showingTitles: List<String>,
    ) : Miss

    data class NotAFileDialog(
        val window: WindowInfo,
    ) : Miss

    data class Several(
        val windows: List<WindowInfo>,
    ) : Miss

    data class NoMatch(
        val showingTitles: List<String>,
    ) : Miss
}

internal fun chooseFileDialog(
    described: List<DescribedWindow>,
    selector: WindowSelector?,
): FileDialogChoice {
    if (selector == null) return chooseOnlyFileDialog(described)
    return when (val choice = chooseWindow(described, selector)) {
        is WindowChoice.Chosen -> requireFileDialog(choice.window)
        is WindowChoice.NoMatch -> FileDialogChoice.NoMatch(choice.showingTitles)
        is WindowChoice.Several -> FileDialogChoice.Several(choice.windows)
    }
}

internal fun FileDialogChoice.Miss.toAgentError(): AgentError =
    when (this) {
        is FileDialogChoice.NoFileDialog -> AgentError.NotFound(showingTitles, MissingSubject.FILE_DIALOG)
        is FileDialogChoice.NotAFileDialog -> AgentError.BadRequest(notAFileDialogText(window))
        is FileDialogChoice.Several -> AgentError.Ambiguous(matches = emptyList(), windows = windows)
        is FileDialogChoice.NoMatch -> WindowChoice.NoMatch(showingTitles).toAgentError()
    }

private fun chooseOnlyFileDialog(described: List<DescribedWindow>): FileDialogChoice {
    val dialogs = described.mapNotNull(::chosenIfFileDialog)
    return when (dialogs.size) {
        0 -> FileDialogChoice.NoFileDialog(described.map { window -> window.info.title })
        1 -> dialogs.single()
        else -> FileDialogChoice.Several(dialogs.map { dialog -> dialog.window.info })
    }
}

private fun requireFileDialog(window: DescribedWindow): FileDialogChoice =
    chosenIfFileDialog(window) ?: FileDialogChoice.NotAFileDialog(window.info)

private fun chosenIfFileDialog(window: DescribedWindow): FileDialogChoice.Chosen? {
    val dialog = window.info.fileDialog ?: return null
    return FileDialogChoice.Chosen(window, dialog)
}
