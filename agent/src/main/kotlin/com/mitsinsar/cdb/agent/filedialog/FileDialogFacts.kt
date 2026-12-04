package com.mitsinsar.cdb.agent.filedialog

import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import java.awt.FileDialog

internal fun fileDialogFactsOf(dialog: FileDialog): FileDialogInfo =
    FileDialogInfo(
        mode = modeOf(dialog),
        directory = dialog.directory,
        file = dialog.file,
        allowsSeveral = dialog.isMultipleMode,
    )

private fun modeOf(dialog: FileDialog): FileDialogMode =
    when (dialog.mode) {
        FileDialog.LOAD -> FileDialogMode.OPEN
        FileDialog.SAVE -> FileDialogMode.SAVE
        else -> FileDialogMode.UNKNOWN
    }
