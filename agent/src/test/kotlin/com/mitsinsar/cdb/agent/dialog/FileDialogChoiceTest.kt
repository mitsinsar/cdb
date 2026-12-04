package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.window.FakeWindowHandle
import com.mitsinsar.cdb.agent.window.FakeWindowState
import com.mitsinsar.cdb.agent.window.describeWindows
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FileDialogChoiceTest {
    private val info = FileDialogInfo(FileDialogMode.OPEN, directory = null, file = null, allowsSeveral = false)
    private val main = FakeWindowHandle(FakeWindowState(title = "cdb sample"))
    private val openDialog = fileDialog("Open")
    private val saveDialog = fileDialog("Save")

    @Test
    fun `chooses the only file dialog when no window is named`() {
        val described = describeWindows(listOf(main, openDialog))

        val choice = chooseFileDialog(described, selector = null)

        assertEquals(FileDialogChoice.Chosen(described[1], info), choice)
    }

    @Test
    fun `reports no file dialog with the showing titles`() {
        val described = describeWindows(listOf(main))

        val choice = chooseFileDialog(described, selector = null)

        assertEquals(FileDialogChoice.NoFileDialog(listOf("cdb sample")), choice)
    }

    @Test
    fun `reports several file dialogs when two are open`() {
        val described = describeWindows(listOf(main, openDialog, saveDialog))

        val choice = chooseFileDialog(described, selector = null)

        assertEquals(FileDialogChoice.Several(described.drop(1).map { window -> window.info }), choice)
    }

    @Test
    fun `refuses a named window that is not a file dialog`() {
        val described = describeWindows(listOf(main, openDialog))

        val choice = chooseFileDialog(described, WindowSelector.ByIndex(0))

        assertEquals(FileDialogChoice.NotAFileDialog(described[0].info), choice)
    }

    @Test
    fun `chooses a named file dialog among two`() {
        val described = describeWindows(listOf(main, openDialog, saveDialog))

        val choice = chooseFileDialog(described, WindowSelector.ByTitle("Save"))

        assertEquals(FileDialogChoice.Chosen(described[2], info), choice)
    }

    private fun fileDialog(title: String) =
        FakeWindowHandle(FakeWindowState(title = title, kind = WindowKind.DIALOG, fileDialog = info))
}
