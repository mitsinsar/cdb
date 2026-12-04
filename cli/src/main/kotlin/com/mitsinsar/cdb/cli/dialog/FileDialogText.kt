package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.window.FileDialogMode

internal const val CLI_CHOOSE_NAME = "cdb dialog choose <path>"
internal const val CLI_CANCEL_NAME = "cdb dialog cancel"

internal object FileDialogText {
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
