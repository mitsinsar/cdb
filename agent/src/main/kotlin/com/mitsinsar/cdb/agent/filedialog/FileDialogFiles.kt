package com.mitsinsar.cdb.agent.filedialog

import java.awt.FileDialog
import java.io.File
import java.lang.instrument.Instrumentation

private const val ACCESSOR_PACKAGE = "sun.awt"
private const val ACCESSOR_CLASS = "sun.awt.AWTAccessor"
private const val FILE_DIALOG_ACCESSOR_CLASS = "sun.awt.AWTAccessor\$FileDialogAccessor"
private const val GET_FILE_DIALOG_ACCESSOR = "getFileDialogAccessor"
private const val SET_FILES = "setFiles"

internal enum class FilesUpdate { SET, NOT_SET }

// FileDialog.getFiles() has no public setter, so the chosen files reach it only through the JDK-internal
// sun.awt.AWTAccessor.FileDialogAccessor, the way the platform's own dialog peers fill it. Instrumentation exports
// its package to the module the agent is loaded in, the class path's unnamed module, so the app's own code on the
// class path can reach it too; this file is the only place that relies on it.
internal class FileDialogFiles(
    private val instrumentation: Instrumentation?,
) {
    fun set(
        dialog: FileDialog,
        files: List<File>,
    ): FilesUpdate {
        val instrumentation = instrumentation ?: return FilesUpdate.NOT_SET
        return runCatching {
            exportAccessorPackage(instrumentation)
            setThroughAccessor(dialog, files)
        }.fold(onSuccess = { FilesUpdate.SET }, onFailure = { FilesUpdate.NOT_SET })
    }

    private fun exportAccessorPackage(instrumentation: Instrumentation) {
        val desktopModule = FileDialog::class.java.module
        val agentModule = FileDialogFiles::class.java.module
        instrumentation.redefineModule(
            desktopModule,
            emptySet(),
            mapOf(ACCESSOR_PACKAGE to setOf(agentModule)),
            emptyMap(),
            emptySet(),
            emptyMap(),
        )
    }

    private fun setThroughAccessor(
        dialog: FileDialog,
        files: List<File>,
    ) {
        val accessor = Class.forName(ACCESSOR_CLASS).getMethod(GET_FILE_DIALOG_ACCESSOR).invoke(null)
        val setFiles =
            Class
                .forName(FILE_DIALOG_ACCESSOR_CLASS)
                .getMethod(SET_FILES, FileDialog::class.java, Array<File>::class.java)
        setFiles.invoke(accessor, dialog, files.toTypedArray())
    }
}
