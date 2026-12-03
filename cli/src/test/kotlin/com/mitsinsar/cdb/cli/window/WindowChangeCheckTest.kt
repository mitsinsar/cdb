package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowChangeCheckTest {
    @Test
    fun `accepts a window at the asked position`() {
        val check = checkWindowChange(WindowChange.Move(-20_000, -20_000), MAIN_WINDOW, SAMPLE_APP)

        assertEquals(ChangeCheck.Done, check)
    }

    @Test
    fun `reports a window at another position`() {
        val window = MAIN_WINDOW.copy(bounds = Bounds(0.0, 25.0, 900.0, 400.0))

        val check = checkWindowChange(WindowChange.Move(-100, -100), window, SAMPLE_APP)

        val expected =
            "Window 0 \"cdb sample\" of SampleAppKt (pid 4812) is at 0,25, not -100,-100: " +
                "the system kept it there, for example to keep it on a screen."
        assertEquals(ChangeCheck.NotAsAsked(expected), check)
    }

    @Test
    fun `accepts a window of the asked size`() {
        val check = checkWindowChange(WindowChange.Resize(900, 400), MAIN_WINDOW, SAMPLE_APP)

        assertEquals(ChangeCheck.Done, check)
    }

    @Test
    fun `reports a window of another size`() {
        val window = MAIN_WINDOW.copy(bounds = Bounds(0.0, 0.0, 400.0, 300.0))

        val check = checkWindowChange(WindowChange.Resize(200, 100), window, SAMPLE_APP)

        val expected =
            "Window 0 \"cdb sample\" of SampleAppKt (pid 4812) is 400x300, not 200x100: " +
                "the app or the system kept it at that size, for example because of a minimum size."
        assertEquals(ChangeCheck.NotAsAsked(expected), check)
    }

    @Test
    fun `reports a window that is not minimised`() {
        val check = checkWindowChange(WindowChange.Minimise, MAIN_WINDOW, SAMPLE_APP)

        val expected =
            "Window 0 \"cdb sample\" of SampleAppKt (pid 4812) is not minimised: " +
                "the system did not minimise it."
        assertEquals(ChangeCheck.NotAsAsked(expected), check)
    }

    @Test
    fun `reports a window still minimised after restore`() {
        val window = MAIN_WINDOW.copy(states = listOf(WindowState.MINIMISED))

        val check = checkWindowChange(WindowChange.Restore, window, SAMPLE_APP)

        val expected =
            "Window 0 \"cdb sample\" of SampleAppKt (pid 4812) is still minimised: " +
                "the system did not restore it."
        assertEquals(ChangeCheck.NotAsAsked(expected), check)
    }

    @Test
    fun `reports a window still maximised after restore`() {
        val window = MAIN_WINDOW.copy(states = listOf(WindowState.MAXIMISED))

        val check = checkWindowChange(WindowChange.Restore, window, SAMPLE_APP)

        val expected =
            "Window 0 \"cdb sample\" of SampleAppKt (pid 4812) is still maximised: " +
                "the system did not restore it."
        assertEquals(ChangeCheck.NotAsAsked(expected), check)
    }

    @Test
    fun `reports a window that did not get focus`() {
        val check = checkWindowChange(WindowChange.Focus, MAIN_WINDOW, SAMPLE_APP)

        val expected =
            "Window 0 \"cdb sample\" of SampleAppKt (pid 4812) did not get keyboard focus: " +
                "the system did not let SampleAppKt bring it to the front. Click the window once, then try again."
        assertEquals(ChangeCheck.NotAsAsked(expected), check)
    }
}
