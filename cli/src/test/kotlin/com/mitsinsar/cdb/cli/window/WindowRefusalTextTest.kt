package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.dialog.CLI_FILE_DIALOG_NAMES
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val REFUSED_APP = RefusedApp(SAMPLE_APP, CLI_FILE_DIALOG_NAMES)

class WindowRefusalTextTest {
    @Test
    fun `refuses to minimise a dialog naming its owner`() {
        val refused = CommandResult.WindowRefused(SAVE_DIALOG, WindowRefusal.NOT_A_FRAME)

        val message = WindowRefusalText.refusal(refused, WindowChange.Minimise, REFUSED_APP)

        val expected =
            "Window 1 \"Save changes?\" of SampleAppKt (pid 4812) is a dialog, and only frames can be minimised " +
                "or restored. Minimise window 0, which owns it."
        assertEquals(expected, message)
    }

    @Test
    fun `refuses to minimise a dialog without an owner`() {
        val refused = CommandResult.WindowRefused(SAVE_DIALOG.copy(ownerIndex = null), WindowRefusal.NOT_A_FRAME)

        val message = WindowRefusalText.refusal(refused, WindowChange.Minimise, REFUSED_APP)

        val expected =
            "Window 1 \"Save changes?\" of SampleAppKt (pid 4812) is a dialog, and only frames can be minimised " +
                "or restored."
        assertEquals(expected, message)
    }

    @Test
    fun `says the system cannot minimise`() {
        val refused = CommandResult.WindowRefused(MAIN_WINDOW, WindowRefusal.STATE_NOT_SUPPORTED)

        val message = WindowRefusalText.refusal(refused, WindowChange.Minimise, REFUSED_APP)

        val expected =
            "This system does not let Java minimise windows, so window 0 \"cdb sample\" of SampleAppKt (pid 4812) " +
                "was left as it was."
        assertEquals(expected, message)
    }

    @Test
    fun `refuses to focus a popup`() {
        val popup = MAIN_WINDOW.copy(index = 2, title = "", kind = WindowKind.WINDOW)
        val refused = CommandResult.WindowRefused(popup, WindowRefusal.NOT_FOCUSABLE)

        val message = WindowRefusalText.refusal(refused, WindowChange.Focus, REFUSED_APP)

        assertEquals("Window 2 of SampleAppKt (pid 4812) is a popup that cannot take keyboard focus.", message)
    }

    @Test
    fun `points at the dialog commands when the window is a file dialog`() {
        val dialog = SAVE_DIALOG.copy(title = "Open \"file\" 開く")
        val refused = CommandResult.WindowRefused(dialog, WindowRefusal.FILE_DIALOG)

        val message = WindowRefusalText.refusal(refused, WindowChange.Minimise, REFUSED_APP)

        val expected =
            "\"Open \\\"file\\\" 開く\" is a native file dialog; cdb cannot read inside it. " +
                "Answer it with cdb dialog choose <path> or cdb dialog cancel."
        assertEquals(expected, message)
    }
}
