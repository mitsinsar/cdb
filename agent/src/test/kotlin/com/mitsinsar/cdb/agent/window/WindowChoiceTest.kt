package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.protocol.request.WindowSelector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowChoiceTest {
    private val main = FakeWindowHandle(FakeWindowState(title = "cdb sample"))
    private val dialog = FakeWindowHandle(FakeWindowState(title = "Dialog"))

    @Test
    fun `chooses the window with the title`() {
        val described = describeWindows(listOf(main, dialog))

        val choice = chooseWindow(described, WindowSelector.ByTitle("Dialog"))

        assertEquals(WindowChoice.Chosen(described[1]), choice)
    }

    @Test
    fun `chooses the window with the index`() {
        val described = describeWindows(listOf(main, dialog))

        val choice = chooseWindow(described, WindowSelector.ByIndex(0))

        assertEquals(WindowChoice.Chosen(described[0]), choice)
    }

    @Test
    fun `chooses the only window when none is named`() {
        val described = describeWindows(listOf(main))

        val choice = chooseWindow(described, selector = null)

        assertEquals(WindowChoice.Chosen(described.single()), choice)
    }

    @Test
    fun `reports several windows when none is named`() {
        val described = describeWindows(listOf(main, dialog))

        val choice = chooseWindow(described, selector = null)

        assertEquals(WindowChoice.Several(described.map { window -> window.info }), choice)
    }

    @Test
    fun `reports several windows with the same title`() {
        val untitled = List(2) { FakeWindowHandle(FakeWindowState(title = "Untitled")) }
        val described = describeWindows(listOf(main) + untitled)

        val choice = chooseWindow(described, WindowSelector.ByTitle("Untitled"))

        assertEquals(WindowChoice.Several(described.drop(1).map { window -> window.info }), choice)
    }

    @Test
    fun `reports the showing titles when nothing matches`() {
        val described = describeWindows(listOf(main, dialog))

        val choice = chooseWindow(described, WindowSelector.ByTitle("Settings"))

        assertEquals(WindowChoice.NoMatch(listOf("cdb sample", "Dialog")), choice)
    }

    @Test
    fun `reports no window when none is showing`() {
        val choice = chooseWindow(emptyList(), selector = null)

        assertEquals(WindowChoice.NoMatch(emptyList()), choice)
    }
}
