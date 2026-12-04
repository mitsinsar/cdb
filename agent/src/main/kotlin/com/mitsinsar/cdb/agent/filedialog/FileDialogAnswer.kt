package com.mitsinsar.cdb.agent.filedialog

import java.awt.FileDialog
import java.io.File

internal sealed interface FileDialogAnswer {
    data class Chosen(
        val paths: List<File>,
    ) : FileDialogAnswer

    data object Cancelled : FileDialogAnswer
}

internal fun answerFileDialog(
    dialog: FileDialog,
    answer: FileDialogAnswer,
    files: FileDialogFiles,
): FilesUpdate {
    val update =
        when (answer) {
            is FileDialogAnswer.Chosen -> choose(dialog, answer.paths, files)
            FileDialogAnswer.Cancelled -> cancel(dialog, files)
        }
    dialog.dispose()
    return update
}

private fun choose(
    dialog: FileDialog,
    paths: List<File>,
    files: FileDialogFiles,
): FilesUpdate {
    val firstPath = paths.first()
    dialog.directory = directoryOf(firstPath)
    dialog.file = firstPath.name
    return files.set(dialog, paths)
}

private fun cancel(
    dialog: FileDialog,
    files: FileDialogFiles,
): FilesUpdate {
    dialog.directory = null
    dialog.file = null
    return files.set(dialog, emptyList())
}

private fun directoryOf(path: File): String? {
    val parent = path.parent ?: return null
    if (parent.endsWith(File.separator)) return parent
    return parent + File.separator
}
