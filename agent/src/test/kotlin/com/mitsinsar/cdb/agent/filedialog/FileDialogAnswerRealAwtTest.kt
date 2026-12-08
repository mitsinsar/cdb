package com.mitsinsar.cdb.agent.filedialog

import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

private val chosenDirectory = "${File.separator}tmp${File.separator}"

@Tag("real-awt")
class FileDialogAnswerRealAwtTest {
    private val owner = Frame()
    private val dialog = FileDialog(owner)
    private val files = FileDialogFiles(instrumentation = null)

    @AfterEach
    fun disposeWindows() {
        dialog.dispose()
        owner.dispose()
    }

    @Test
    fun `sets file and directory when a path is chosen`() {
        answerOnEventThread(FileDialogAnswer.Chosen(listOf(File("/tmp/spike.txt"))))

        assertEquals("spike.txt", dialog.file)
        assertEquals(chosenDirectory, dialog.directory)
        assertFalse(dialog.isDisplayable)
    }

    @Test
    fun `keeps file and directory when the files cannot be set`() {
        dialog.isMultipleMode = true

        val update = answerOnEventThread(FileDialogAnswer.Chosen(listOf(File("/tmp/a.txt"), File("/tmp/b.txt"))))

        assertEquals(FilesUpdate.NOT_SET, update)
        assertEquals("a.txt", dialog.file)
        assertEquals(chosenDirectory, dialog.directory)
    }

    @Test
    fun `clears file and directory when cancelled`() {
        dialog.directory = "/tmp/"
        dialog.file = "spike.txt"

        answerOnEventThread(FileDialogAnswer.Cancelled)

        assertNull(dialog.file)
        assertNull(dialog.directory)
        assertFalse(dialog.isDisplayable)
    }

    @Test
    fun `describes a save dialog that allows one file`() {
        val saveDialog = FileDialog(owner, "Save report", FileDialog.SAVE)
        saveDialog.directory = "/tmp/"
        saveDialog.file = "report.txt"

        val facts = fileDialogFactsOf(saveDialog)

        assertEquals(FileDialogInfo(FileDialogMode.SAVE, "/tmp/", "report.txt", allowsSeveral = false), facts)
    }

    private fun answerOnEventThread(answer: FileDialogAnswer): FilesUpdate {
        var update = FilesUpdate.NOT_SET
        EventQueue.invokeAndWait { update = answerFileDialog(dialog, answer, files) }
        return update
    }
}
