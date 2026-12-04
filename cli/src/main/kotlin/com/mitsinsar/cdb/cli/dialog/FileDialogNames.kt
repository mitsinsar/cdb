package com.mitsinsar.cdb.cli.dialog

private const val CLI_CHOOSE_NAME = "cdb dialog choose <path>"
private const val CLI_CANCEL_NAME = "cdb dialog cancel"

internal data class FileDialogNames(
    val choose: String,
    val cancel: String,
) {
    fun hint(title: String): String = FileDialogText.hint(title, choose, cancel)

    fun untitledHint(): String = FileDialogText.untitledHint(choose, cancel)
}

internal val CLI_FILE_DIALOG_NAMES = FileDialogNames(CLI_CHOOSE_NAME, CLI_CANCEL_NAME)
