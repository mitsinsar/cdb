package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.mcp.MCP_PARAMETER_NAMES
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val APP_LABEL = "SampleAppKt (pid 4812)"

class WindowTextTest {
    private val dialogFrame = SAVE_DIALOG.copy(title = "Dialog", kind = MAIN_WINDOW.kind)

    @Test
    fun `lists the windows when none is named`() {
        val several = SeveralWindows(APP_LABEL, WINDOW_FLAG, listOf(MAIN_WINDOW, dialogFrame))

        val message = WindowText.severalWindows(several)

        val expected =
            "SampleAppKt (pid 4812) has 2 windows; name one with -w:\n" +
                "  0  frame  \"cdb sample\"\n" +
                "  1  frame  \"Dialog\""
        assertEquals(expected, message)
    }

    @Test
    fun `lists the windows that share a title`() {
        val untitled = listOf(MAIN_WINDOW.copy(title = "Untitled"), SAVE_DIALOG.copy(title = "Untitled"))

        val message = WindowText.severalTitled(SeveralWindows(APP_LABEL, WINDOW_FLAG, untitled), "Untitled")

        val expected =
            "2 windows of SampleAppKt (pid 4812) are titled \"Untitled\"; name one by index with -w:\n" +
                "  0  frame   \"Untitled\"\n" +
                "  1  dialog  \"Untitled\""
        assertEquals(expected, message)
    }

    @Test
    fun `names the window parameter in mcp`() {
        val several = SeveralWindows(APP_LABEL, MCP_PARAMETER_NAMES.window, listOf(MAIN_WINDOW, dialogFrame))

        val message = WindowText.severalWindows(several)

        assertEquals("SampleAppKt (pid 4812) has 2 windows; name one with \"window\":", message.lines().first())
    }
}
