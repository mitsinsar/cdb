package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.menu.MAIN_WINDOW
import com.mitsinsar.cdb.cli.menu.MenuPrinter
import com.mitsinsar.cdb.cli.menu.SAMPLE_MENUS
import com.mitsinsar.cdb.cli.menu.WORK_ITEM
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.MenuRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU_INVOKE
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val NOTES = samplePortFile(pid = 101, name = "Notes")
private val MENU_INFO =
    CommandResult.InfoResult("0.9.0", windowCount = 1, SLICE_ONE_COMMANDS + listOf(COMMAND_MENU, COMMAND_MENU_INVOKE))

private val MENU_INFO_ANSWER = ClientResult.Answered(Response.Outcome.Success(MENU_INFO))

class MenuCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()

    @Test
    fun `lists the menu bar with no path`() {
        val listed = CommandResult.MenuList(MAIN_WINDOW, SAMPLE_MENUS)

        val answer = tools(listed).menu(MenuRequest(window = "Main")) as ToolAnswer.Succeeded

        assertEquals(MenuPrinter.text(SAMPLE_MENUS), answer.text)
        assertEquals(MenuPrinter.listJson(NOTES, listed).toJsonText(), answer.json.toJsonText())
        assertEquals(listOf<Command>(Command.ListMenu(WindowSelector.ByTitle("Main"))), sent)
    }

    @Test
    fun `chooses an item with a path`() {
        val invoked = CommandResult.MenuInvoked(MAIN_WINDOW, listOf("View", "Work"), WORK_ITEM)

        val answer = tools(invoked).menu(MenuRequest(path = listOf("View", "Work"))) as ToolAnswer.Succeeded

        assertEquals("Chose View > Work in Notes (pid 101)", answer.text)
        assertEquals(MenuPrinter.invokedJson(NOTES, invoked).toJsonText(), answer.json.toJsonText())
        assertEquals(listOf<Command>(Command.InvokeMenu(null, listOf("View", "Work"))), sent)
    }

    @Test
    fun `answers with the closest names when no item matches`() {
        val missing = AgentError.NotFound(listOf("Work", "Export…"), MissingSubject.MENU)

        val answer = tools(missing).menu(MenuRequest(path = listOf("View", "Wrk")))

        val expected = "No menu entry \"View > Wrk\" in Notes (pid 101). Closest: \"Work\", \"Export…\""
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `answers that the app has no menu bar`() {
        val missing = AgentError.NotFound(emptyList(), MissingSubject.MENU)

        val answer = tools(missing).menu(MenuRequest())

        assertEquals(ToolAnswer.Failed("No menu bar in Notes (pid 101)"), answer)
    }

    @Test
    fun `answers a disabled item with the agent's refusal`() {
        val disabled = AgentError.BadRequest("\"Export…\" is disabled")

        val answer = tools(disabled).menu(MenuRequest(path = listOf("View", "Export…")))

        val expected = "Notes (pid 101) rejected the request: \"Export…\" is disabled"
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    private fun tools(result: CommandResult) = tools(Response.Outcome.Success(result))

    private fun tools(error: AgentError) = tools(Response.Outcome.Failure(error))

    private fun tools(outcome: Response.Outcome): CliCdbTools {
        writePortFile(home, NOTES)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering MENU_INFO_ANSWER
            sent.add(command)
            ClientResult.Answered(outcome)
        }
    }
}
