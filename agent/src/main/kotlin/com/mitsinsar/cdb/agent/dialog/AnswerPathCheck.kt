package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import java.io.File

internal class AnswerPathCheck(
    private val dialog: FileDialogInfo,
    private val title: String,
) {
    fun problemWith(readings: List<PathReading>): String? {
        if (readings.size > 1 && !dialog.allowsSeveral) return tooManyPathsText(title, readings.size)
        return readings.firstNotNullOfOrNull { reading -> problemWith(reading) }
    }

    private fun problemWith(reading: PathReading): String? {
        if (!File(reading.path).isAbsolute) return relativePathText(reading.path)
        if (dialog.mode == FileDialogMode.SAVE) return saveProblemWith(reading)
        return if (reading.exists) null else missingFileText(reading.path)
    }

    private fun saveProblemWith(reading: PathReading): String? {
        if (reading.isParentFolder) return null
        return missingFolderText(File(reading.path).parent, title)
    }
}
