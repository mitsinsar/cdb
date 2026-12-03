package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CdbAppSendTest {
    private val demo = samplePortFile(pid = 4812, name = "Demo")
    private val tap = Command.Tap(TapTarget.ByText("Save", TextMatch.EXACT, index = null), window = null)

    @Test
    fun `returns the result of an answered command`() {
        val tapped = CommandResult.Tapped(node = null)
        val app = appAnswering(ClientResult.Answered(Response.Outcome.Success(tapped)))

        val result = app.send(tap)

        assertEquals(tapped, result)
    }

    @Test
    fun `sends with the read timeout of the command`() {
        val readTimeouts = mutableListOf<Long>()
        val app =
            CdbApp(demo, AGENT_VERSION) { _, _, readTimeoutMs ->
                readTimeouts += readTimeoutMs
                ClientResult.Answered(Response.Outcome.Success(CommandResult.Waited(WaitOutcome.Idle)))
            }

        app.send(Command.Wait(WaitCondition.Idle, window = null, timeoutMs = 30_000L, pollMs = 100L, quietForMs = 300L))

        assertEquals(listOf(45_000L), readTimeouts)
    }

    @Test
    fun `throws refused with the agent error and its message`() {
        val notFound = AgentError.NotFound(closest = listOf("Settings"))
        val app = appAnswering(ClientResult.Answered(Response.Outcome.Failure(notFound)))

        val error = assertThrows<CdbException.Refused> { app.send(tap) }

        val expected = "Demo (pid 4812) refused tap: No element matches. Closest: \"Settings\""
        assertEquals(listOf<Any?>(notFound, expected), listOf<Any?>(error.error, error.message))
    }

    @Test
    fun `throws unreachable naming the app when the connection fails`() {
        val app = appAnswering(ClientResult.Unreachable("could not talk to the agent: Connection refused"))

        val error = assertThrows<CdbException.Unreachable> { app.send(tap) }

        assertEquals("Could not reach Demo (pid 4812): could not talk to the agent: Connection refused", error.message)
    }

    private fun appAnswering(answer: ClientResult): CdbApp = CdbApp(demo, AGENT_VERSION) { _: PortFile, _, _ -> answer }

    private companion object {
        const val AGENT_VERSION = "0.2.0"
    }
}
