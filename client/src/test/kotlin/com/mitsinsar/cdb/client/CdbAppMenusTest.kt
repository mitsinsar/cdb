package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CdbAppMenusTest {
    private val sent = mutableListOf<Command>()
    private val window =
        WindowInfo(0, "Notes", WindowKind.FRAME, Bounds(0.0, 0.0, 100.0, 100.0), 1.0, emptyList(), null)
    private val work = MenuEntry("Work", MenuEntryKind.ITEM, "meta+3", true, null, emptyList())
    private val view = MenuEntry("View", MenuEntryKind.MENU, null, true, null, listOf(work))

    @Test
    fun `lists the menus of a window`() {
        val firstWindow = WindowSelector.ByIndex(0)

        val menus = appAnswering(CommandResult.MenuList(window, listOf(view))).menus(firstWindow)

        assertEquals(listOf(view), menus)
        assertEquals(listOf<Command>(Command.ListMenu(firstWindow)), sent)
    }

    @Test
    fun `sends a menu invoke with the path`() {
        val invoked = CommandResult.MenuInvoked(window, listOf("View", "Work"), work)

        val item = appAnswering(invoked).menu("View", "Work")

        assertEquals(work, item)
        assertEquals(listOf<Command>(Command.InvokeMenu(window = null, path = listOf("View", "Work"))), sent)
    }

    @Test
    fun `sends a path of one menu name`() {
        val ending = AgentError.BadRequest("\"View\" is a menu; name one of its items: \"Work\"")

        assertThrows<CdbException.Refused> { appFailing(ending).menu("View") }

        assertEquals(listOf<Command>(Command.InvokeMenu(window = null, path = listOf("View"))), sent)
    }

    @Test
    fun `throws refused for a missing item`() {
        val missing = AgentError.NotFound(listOf("Work"), MissingSubject.MENU)

        val refusal = assertThrows<CdbException.Refused> { appFailing(missing).menu("View", "Wrk") }

        assertEquals(missing, refusal.error)
    }

    @Test
    fun `throws refused for a disabled item`() {
        val disabled = AgentError.BadRequest("\"Work\" is disabled")

        val refusal = assertThrows<CdbException.Refused> { appFailing(disabled).menu("View", "Work") }

        assertEquals(disabled, refusal.error)
    }

    private fun appAnswering(result: CommandResult): CdbApp = appWith(Response.Outcome.Success(result))

    private fun appFailing(error: AgentError): CdbApp = appWith(Response.Outcome.Failure(error))

    private fun appWith(outcome: Response.Outcome): CdbApp =
        CdbApp(samplePortFile(pid = 101, name = "Notes"), "0.2.0") { _, command, _ ->
            sent += command
            ClientResult.Answered(outcome)
        }
}
