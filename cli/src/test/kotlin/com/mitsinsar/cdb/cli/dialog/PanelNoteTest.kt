package com.mitsinsar.cdb.cli.dialog

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PanelNoteTest {
    @Test
    fun `says the macOS panel stays until the app quits`() {
        assertEquals(
            "The macOS panel stays on screen until the app quits; cdb can keep driving the app.",
            panelNoteFor(MAC_OS_NAME),
        )
    }

    @Test
    fun `says the system dialog may stay on other systems`() {
        assertEquals("The system's dialog may stay on screen until closed by hand.", panelNoteFor("Windows 11"))
    }
}
