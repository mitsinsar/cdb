package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.window.FakeWindowHandle
import com.mitsinsar.cdb.agent.window.FakeWindowState
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ListMenuCommandTest {
    @Test
    fun `answers the menus of the window with a menu bar`() {
        val window = FakeWindowHandle(FakeWindowState(title = "cdb sample", menuBar = SampleMenuBar().menuBar))
        val command = ListMenuCommand(EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)) { listOf(window) }

        val outcome = command.handle(Command.ListMenu(window = null), ClientLink { false })

        val list = (outcome as Outcome.Success).result as CommandResult.MenuList
        assertEquals("cdb sample", list.window.title)
        assertEquals(listOf("View", "Help"), list.menus.map { entry -> entry.name })
        assertEquals(MenuEntryKind.MENU, list.menus.first().kind)
    }
}
