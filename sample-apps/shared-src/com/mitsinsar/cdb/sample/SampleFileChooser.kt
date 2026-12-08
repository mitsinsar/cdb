package com.mitsinsar.cdb.sample

import java.awt.Component
import java.awt.Frame
import javax.swing.JDialog
import javax.swing.JFileChooser

private const val FILE_CHOOSER_PROPERTY = "cdb.sample.fileChooser"
private const val FILE_CHOOSER_FOLDER_PROPERTY = "cdb.sample.fileChooserFolder"
private const val FILE_CHOOSER_SAVE_PROPERTY = "cdb.sample.fileChooserSave"
private const val FILE_CHOOSER_TITLE = "Choose sample"
private const val ANSWER_LINE_START = "cdb-sample: file chooser answered"
private const val CANCELLED_ANSWER = "cancelled"

internal fun openRequestedFileChooser(owner: Frame) {
    if (!System.getProperty(FILE_CHOOSER_PROPERTY).toBoolean()) return
    println("$ANSWER_LINE_START ${chooseFile(owner)}")
}

private fun chooseFile(owner: Frame): String {
    val chooser = SampleFileChooser(System.getProperty(FILE_CHOOSER_FOLDER_PROPERTY))
    chooser.dialogTitle = FILE_CHOOSER_TITLE
    val answer = showDialog(chooser, owner)
    if (answer != JFileChooser.APPROVE_OPTION) return CANCELLED_ANSWER
    return chooser.selectedFile.absolutePath
}

private fun showDialog(
    chooser: JFileChooser,
    owner: Frame,
): Int {
    if (System.getProperty(FILE_CHOOSER_SAVE_PROPERTY).toBoolean()) return chooser.showSaveDialog(owner)
    return chooser.showOpenDialog(owner)
}

// JFileChooser packs and places its dialog before returning it, and the decoration and the window type can only be
// set while the dialog is not displayable, so the packed dialog is released first.
private class SampleFileChooser(
    folder: String?,
) : JFileChooser(folder) {
    override fun createDialog(parent: Component?): JDialog {
        val dialog = super.createDialog(parent)
        if (!isSampleOffscreen()) return dialog
        dialog.dispose()
        moveDialogOffscreen(dialog)
        return dialog
    }
}
