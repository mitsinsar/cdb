package com.mitsinsar.cdb.cli.dialog

import com.mitsinsar.cdb.protocol.window.FileDialogMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FileDialogTextTest {
    @Test
    fun `names the title and both ways to answer in the hint`() {
        val hint = FileDialogText.hint("Open file", "cdb dialog choose <path>", "cdb dialog cancel")

        val expected =
            "\"Open file\" is a native file dialog; cdb cannot read inside it. " +
                "Answer it with cdb dialog choose <path> or cdb dialog cancel."
        assertEquals(expected, hint)
    }

    @Test
    fun `prints a title with quotes and non-ASCII characters in the hint`() {
        val hint = CLI_FILE_DIALOG_NAMES.hint("Ouvrir \"résumé\" 開く")

        assertEquals(true, hint.startsWith("\"Ouvrir \\\"résumé\\\" 開く\" is a native file dialog;"))
    }

    @Test
    fun `points at the dialog commands without a title`() {
        val expected =
            "The window is a native file dialog; cdb cannot read inside it. " +
                "Answer it with cdb dialog choose <path> or cdb dialog cancel."
        assertEquals(expected, CLI_FILE_DIALOG_NAMES.untitledHint())
    }

    @Test
    fun `lists the windows showing when no file dialog is open`() {
        val message = FileDialogText.noFileDialog("Notes (pid 101)", listOf("Main", "Settings"))

        assertEquals("No file dialog open in Notes (pid 101). Showing: \"Main\", \"Settings\"", message)
    }

    @Test
    fun `omits the showing list when no window is showing`() {
        assertEquals(
            "No file dialog open in Notes (pid 101).",
            FileDialogText.noFileDialog("Notes (pid 101)", emptyList()),
        )
    }

    @Test
    fun `words the modes as the protocol does`() {
        val words = FileDialogMode.entries.map(FileDialogText::modeWord)

        assertEquals(listOf("open", "save", "unknown"), words)
    }
}
