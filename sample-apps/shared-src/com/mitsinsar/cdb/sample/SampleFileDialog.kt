package com.mitsinsar.cdb.sample

import java.awt.FileDialog
import java.awt.Frame

private const val FILE_DIALOG_PROPERTY = "cdb.sample.fileDialog"
private const val ANSWER_LINE_START = "cdb-sample: file dialog answered"
private const val MISSING_VALUE = "null"
private const val FILES_SEPARATOR = ","

private enum class FileDialogRequest(
    val propertyValue: String,
    val title: String,
    val mode: Int,
    val allowsSeveral: Boolean,
) {
    OPEN("open", "Open sample", FileDialog.LOAD, allowsSeveral = false),
    SAVE("save", "Save sample", FileDialog.SAVE, allowsSeveral = false),
    OPEN_MANY("openMany", "Open several", FileDialog.LOAD, allowsSeveral = true),
}

internal fun openRequestedFileDialog(owner: Frame) {
    val request = requestedFileDialog() ?: return
    val dialog = FileDialog(owner, request.title, request.mode)
    dialog.isMultipleMode = request.allowsSeveral
    dialog.isVisible = true
    println(answerLineOf(dialog))
}

private fun requestedFileDialog(): FileDialogRequest? {
    val propertyValue = System.getProperty(FILE_DIALOG_PROPERTY) ?: return null
    return FileDialogRequest.values().firstOrNull { request -> request.propertyValue == propertyValue }
        ?: error("Unknown $FILE_DIALOG_PROPERTY \"$propertyValue\"")
}

private fun answerLineOf(dialog: FileDialog): String {
    val directory = dialog.directory ?: MISSING_VALUE
    val file = dialog.file ?: MISSING_VALUE
    val files = dialog.files.joinToString(FILES_SEPARATOR) { chosen -> chosen.path }.ifEmpty { MISSING_VALUE }
    return "$ANSWER_LINE_START directory=$directory file=$file files=$files"
}
