package dev.cdb.cli.window

import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.tree.Bounds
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
}
