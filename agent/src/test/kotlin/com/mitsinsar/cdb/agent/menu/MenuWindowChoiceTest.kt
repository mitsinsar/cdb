package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.window.FakeWindowHandle
import com.mitsinsar.cdb.agent.window.FakeWindowState
import com.mitsinsar.cdb.agent.window.describeWindows
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import javax.swing.JMenuBar

class MenuWindowChoiceTest {
    private val mainMenuBar = JMenuBar()
    private val main = FakeWindowHandle(FakeWindowState(title = "cdb sample", menuBar = mainMenuBar))
    private val plain = FakeWindowHandle(FakeWindowState(title = "Plain"))
    private val noMenuBar = MenuWindowChoice.Miss(AgentError.NotFound(emptyList(), MissingSubject.MENU))

    @Test
    fun `chooses the only window with a menu bar`() {
        val described = describeWindows(listOf(plain, main))

        val choice = chooseMenuWindow(described, selector = null)

        assertEquals(MenuWindowChoice.Chosen(described[1], mainMenuBar), choice)
    }

    @Test
    fun `reports several windows with menu bars`() {
        val other = FakeWindowHandle(FakeWindowState(title = "Other", menuBar = JMenuBar()))
        val described = describeWindows(listOf(main, plain, other))

        val choice = chooseMenuWindow(described, selector = null)

        val windows = listOf(described[0].info, described[2].info)
        assertEquals(MenuWindowChoice.Miss(AgentError.Ambiguous(matches = emptyList(), windows = windows)), choice)
    }

    @Test
    fun `reports no menu bar`() {
        val described = describeWindows(listOf(plain))

        val choice = chooseMenuWindow(described, selector = null)

        assertEquals(noMenuBar, choice)
    }

    @Test
    fun `reports no menu bar when the named window has none`() {
        val described = describeWindows(listOf(main, plain))

        val choice = chooseMenuWindow(described, WindowSelector.ByTitle("Plain"))

        assertEquals(noMenuBar, choice)
    }

    @Test
    fun `chooses the named window's menu bar`() {
        val described = describeWindows(listOf(plain, main))

        val choice = chooseMenuWindow(described, WindowSelector.ByIndex(1))

        assertEquals(MenuWindowChoice.Chosen(described[1], mainMenuBar), choice)
    }

    @Test
    fun `uses the frame's menu bar when a dialog is in front`() {
        val dialog =
            FakeWindowHandle(FakeWindowState(title = "Settings", kind = WindowKind.DIALOG, isFocused = true), main)
        val described = describeWindows(listOf(main, dialog))

        val choice = chooseMenuWindow(described, selector = null)

        assertEquals(MenuWindowChoice.Chosen(described[0], mainMenuBar), choice)
    }
}
