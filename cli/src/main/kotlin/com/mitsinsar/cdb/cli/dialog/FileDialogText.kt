package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.window.FileDialogMode

internal const val CLI_CHOOSE_NAME = "cdb dialog choose <path>"
internal const val CLI_CANCEL_NAME = "cdb dialog cancel"

internal const val MAC_PANEL_NOTE = "The macOS panel stays on screen until the app quits; cdb can keep driving the app."
internal const val OTHER_PANEL_NOTE = "The system's dialog may stay on screen until closed by hand."
internal const val FILES_NOT_SET_NOTE =
    "Apps that read FileDialog.getFiles() see no files; getFile() and getDirectory() hold the answer."

internal object FileDialogText {
    const val DIALOG_HELP = "Answer the native file dialog an app has open."
    const val DIALOG_EXAMPLE = "Example: cdb dialog choose ~/notes.txt"
    const val CHOOSE_HELP = "Answer the open file dialog with one or more paths"
    const val CHOOSE_EXAMPLE = "Example: cdb dialog choose ~/notes.txt"
    const val CHOOSE_PATHS_HELP = "Files or folders to choose; relative paths resolve against the current directory."
    const val CANCEL_HELP = "Answer the open file dialog as Cancel"
    const val CANCEL_EXAMPLE = "Example: cdb dialog cancel -w \"Save as\""
    const val WINDOW_OPTION_HELP = "The file dialog's window, by title or index. Default: the open file dialog."

    fun chose(
        paths: List<String>,
        title: String,
    ): String = "Chose ${paths.joinToString(", ")} in ${quoted(title)}"

    fun cancelled(title: String): String = "Cancelled ${quoted(title)}"

    fun hint(
        title: String,
        chooseName: String,
        cancelName: String,
    ): String = "${quoted(title)} is a native file dialog; ${answerAdvice(chooseName, cancelName)}"

    fun untitledHint(
        chooseName: String,
        cancelName: String,
    ): String = "The window is a native file dialog; ${answerAdvice(chooseName, cancelName)}"

    fun cliHint(title: String): String = hint(title, CLI_CHOOSE_NAME, CLI_CANCEL_NAME)

    fun cliUntitledHint(): String = untitledHint(CLI_CHOOSE_NAME, CLI_CANCEL_NAME)

    fun noFileDialog(
        appLabel: String,
        showingTitles: List<String>,
    ): String {
        val missing = "No file dialog open in $appLabel"
        if (showingTitles.isEmpty()) return "$missing."
        return "$missing. Showing: ${showingTitles.joinToString(", ", transform = ::quoted)}"
    }

    fun modeWord(mode: FileDialogMode): String = mode.wireName()

    private fun answerAdvice(
        chooseName: String,
        cancelName: String,
    ): String = "cdb cannot read inside it. Answer it with $chooseName or $cancelName."
}
