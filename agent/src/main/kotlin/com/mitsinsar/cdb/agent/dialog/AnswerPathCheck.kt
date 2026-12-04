package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import java.io.File

internal class AnswerPathCheck(
    private val dialog: FileDialogInfo,
    private val title: String,
    private val facts: PathFacts,
) {
    fun problemWith(paths: List<String>): String? {
        if (paths.size > 1 && !dialog.allowsSeveral) return tooManyPathsText(title, paths.size)
        return paths.firstNotNullOfOrNull { path -> problemWith(path) }
    }

    private fun problemWith(path: String): String? {
        if (!File(path).isAbsolute) return relativePathText(path)
        if (dialog.mode == FileDialogMode.SAVE) return saveProblemWith(path)
        return if (facts.exists(path)) null else missingFileText(path)
    }

    private fun saveProblemWith(path: String): String? {
        val folder = File(path).parent ?: return null
        return if (facts.isFolder(folder)) null else missingFolderText(folder, title)
    }
}
