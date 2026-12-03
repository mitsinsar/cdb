package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.FailedHook
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.net.URI

class CdbAppHookCallsTest {
    private val sent = mutableListOf<Command>()
    private val counter = AppState.Read("counter", JsonNumber(3.0))
    private val dialogOpen = AppState.Read("dialogOpen", JsonBoolean(false))

    @Test
    fun `reads every state`() {
        val states = appAnswering(CommandResult.States(listOf(counter, dialogOpen), hasHooks = true)).readStates()

        assertSent(Command.ReadState(StateSelection.All), listOf(counter, dialogOpen), states)
    }

    @Test
    fun `reads one state`() {
        val state = appAnswering(CommandResult.States(listOf(counter), hasHooks = true)).readState("counter")

        assertSent(Command.ReadState(StateSelection.Named("counter")), counter, state)
    }

    @Test
    fun `throws unexpected result when one state is answered with none`() {
        val app = appAnswering(CommandResult.States(emptyList(), hasHooks = true))

        assertThrows<CdbException.UnexpectedResult> { app.readState("counter") }
    }

    @Test
    fun `throws refused with not found for an unknown state`() {
        val missing = AgentError.NotFound(listOf("counter"), MissingSubject.STATE)

        val refusal = assertThrows<CdbException.Refused> { appFailing(missing).readState("countr") }

        assertEquals(missing, refusal.error)
    }

    @Test
    fun `lists routes`() {
        val routes = CommandResult.Routes(listOf("dialog"), handlesLinks = true, hasHooks = true)

        val listed = appAnswering(routes).routes()

        assertSent(Command.ListRoutes, routes, listed)
    }

    @Test
    fun `opens a route with parameters`() {
        appAnswering(CommandResult.Opened).open("settings", mapOf("tab" to "privacy"))

        assertEquals(listOf(Command.Open(OpenTarget.Route("settings", mapOf("tab" to "privacy")))), sent)
    }

    @Test
    fun `opens a route without parameters`() {
        appAnswering(CommandResult.Opened).open("dialog")

        assertEquals(listOf(Command.Open(OpenTarget.Route("dialog", emptyMap()))), sent)
    }

    @Test
    fun `opens a link`() {
        appAnswering(CommandResult.Opened).openLink(URI("cdbsample://dialog"))

        assertEquals(listOf(Command.Open(OpenTarget.Link("cdbsample://dialog"))), sent)
    }

    @Test
    fun `throws refused with hook failed when the handler threw`() {
        val threw = AgentError.HookFailed(FailedHook.Route("settings"), "java.lang.IllegalStateException: no account")

        val refusal = assertThrows<CdbException.Refused> { appFailing(threw).open("settings") }

        assertEquals(threw, refusal.error)
    }

    private fun assertSent(
        command: Command,
        expected: Any?,
        actual: Any?,
    ) {
        assertEquals(listOf<Any?>(listOf(command), expected), listOf(sent, actual))
    }

    private fun appAnswering(result: CommandResult): CdbApp = appAnsweringWith(Response.Outcome.Success(result))

    private fun appFailing(error: AgentError): CdbApp = appAnsweringWith(Response.Outcome.Failure(error))

    private fun appAnsweringWith(outcome: Response.Outcome): CdbApp =
        CdbApp(samplePortFile(pid = 101, name = "Notes"), "0.14.0") { _, command, _ ->
            sent += command
            ClientResult.Answered(outcome)
        }
}
