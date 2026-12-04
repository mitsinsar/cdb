package com.mitsinsar.cdb.agent.filedialog

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.awt.Dialog
import java.awt.FileDialog
import java.awt.Frame

@Tag("real-awt")
class FileDialogWindowRealAwtTest {
    private val owner = Frame()

    @AfterEach
    fun disposeWindows() {
        owner.dispose()
    }

    @Test
    fun `recognises a file dialog window`() {
        assertTrue(isFileDialog(FileDialog(owner)))
    }

    @Test
    fun `does not take another dialog for a file dialog`() {
        assertFalse(isFileDialog(Dialog(owner)))
    }
}
