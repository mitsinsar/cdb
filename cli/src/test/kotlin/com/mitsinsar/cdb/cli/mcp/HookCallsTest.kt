package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.open.OpenPrinter
import com.mitsinsar.cdb.cli.state.stateJson
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.OpenRequest
import com.mitsinsar.cdb.mcp.tools.cdb.StateRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.request.COMMAND_OPEN
import com.mitsinsar.cdb.protocol.request.COMMAND_ROUTES
import com.mitsinsar.cdb.protocol.request.COMMAND_STATE
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.FailedHook
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.StateFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val BROKEN_EXCEPTION = "java.lang.IllegalStateException: broken on purpose"
private val HOOK_COMMANDS = SLICE_ONE_COMMANDS + listOf(COMMAND_STATE, COMMAND_ROUTES, COMMAND_OPEN)
private val counter = AppState.Read("counter", JsonNumber(3.0))
private val dialogOpen = AppState.Read("dialogOpen", JsonBoolean(false))

class HookCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()

    @Test
    fun `answers every state as text and json`() {
        val states = CommandResult.States(listOf(counter, dialogOpen), hasHooks = true)

        val answer = tools(states).state(StateRequest())

        assertEquals(ToolAnswer.Succeeded("counter     3\ndialogOpen  false", stateJson(states)), answer)
        assertEquals(listOf<Command>(Command.ReadState(StateSelection.All)), sent)
    }

    @Test
    fun `answers one state's value`() {
        val answer = tools(CommandResult.States(listOf(counter), hasHooks = true)).state(StateRequest(name = "counter"))

        assertEquals("3", (answer as ToolAnswer.Succeeded).text)
        assertEquals(listOf<Command>(Command.ReadState(StateSelection.Named("counter"))), sent)
    }

    @Test
    fun `answers a failed reader inside a success`() {
        val broken = AppState.Failed("broken", StateFailure.Threw(BROKEN_EXCEPTION))
        val states = CommandResult.States(listOf(counter, broken), hasHooks = true)

        val answer = tools(states).state(StateRequest())

        val expected =
            "counter  3\nCould not read state \"broken\" in Notes (pid 101): its reader threw $BROKEN_EXCEPTION."
        assertEquals(ToolAnswer.Succeeded(expected, stateJson(states)), answer)
    }

    @Test
    fun `fails for an unknown state`() {
        val miss = AgentError.NotFound(listOf("counter"), MissingSubject.STATE)

        val answer = tools(miss).state(StateRequest(name = "countr"))

        assertEquals(ToolAnswer.Failed("No state \"countr\" in Notes (pid 101). Closest: \"counter\""), answer)
    }

    @Test
    fun `lists routes without a route or link`() {
        val routes = CommandResult.Routes(listOf("dialog"), handlesLinks = true, hasHooks = true)

        val answer = tools(routes).open(OpenRequest())

        val expected = ToolAnswer.Succeeded("route  dialog\nlinks  handled by the app", OpenPrinter.routesJson(routes))
        assertEquals(expected, answer)
        assertEquals(listOf<Command>(Command.ListRoutes), sent)
    }

    @Test
    fun `opens a route with parameters`() {
        val request = OpenRequest(route = "settings", parameters = mapOf("tab" to "privacy"))

        val answer = tools(CommandResult.Opened).open(request)

        val route = OpenTarget.Route("settings", mapOf("tab" to "privacy"))
        val expected =
            ToolAnswer.Succeeded("Opened settings (tab=privacy) in Notes (pid 101).", OpenPrinter.openedJson(route))
        assertEquals(expected, answer)
        assertEquals(listOf<Command>(Command.Open(route)), sent)
    }

    @Test
    fun `opens a link`() {
        val answer = tools(CommandResult.Opened).open(OpenRequest(link = "cdbsample://dialog"))

        assertEquals("Opened cdbsample://dialog in Notes (pid 101).", (answer as ToolAnswer.Succeeded).text)
        assertEquals(listOf<Command>(Command.Open(OpenTarget.Link("cdbsample://dialog"))), sent)
    }

    @Test
    fun `fails with the handler's exception`() {
        val threw = AgentError.HookFailed(FailedHook.Route("settings"), BROKEN_EXCEPTION)

        val answer = tools(threw).open(OpenRequest(route = "settings"))

        val expected = "The handler of route settings in Notes (pid 101) threw $BROKEN_EXCEPTION."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    private fun tools(result: CommandResult): CliCdbTools = tools(Response.Outcome.Success(result))

    private fun tools(error: AgentError): CliCdbTools = tools(Response.Outcome.Failure(error))

    private fun tools(outcome: Response.Outcome): CliCdbTools {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val info = CommandResult.InfoResult("0.14.0", windowCount = 1, HOOK_COMMANDS)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering ClientResult.Answered(Response.Outcome.Success(info))
            sent.add(command)
            ClientResult.Answered(outcome)
        }
    }
}
