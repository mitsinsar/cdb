package dev.cdb.cli.devices

import dev.cdb.cli.discovery.AppInfo
import dev.cdb.cli.discovery.LiveApp
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppProbeTest {
    private val notes = samplePortFile(pid = 101, name = "Notes")

    @Test
    fun `reads the version and window count from an info result`() {
        val answer = ClientResult.Answered(Response.Outcome.Success(CommandResult.InfoResult("0.2.0", 4)))

        val result = probeResultOf(notes, answer)

        assertEquals(ProbeResult.Alive(LiveApp(notes, AppInfo.Known("0.2.0", 4))), result)
    }

    @Test
    fun `lists the app with unknown info when it answers an error`() {
        val answer = ClientResult.Answered(Response.Outcome.Failure(AgentError.Internal("boom")))

        val result = probeResultOf(notes, answer)

        assertEquals(ProbeResult.Alive(LiveApp(notes, AppInfo.Unknown)), result)
    }

    @Test
    fun `lists the app with unknown info when it answers another kind of result`() {
        val other = CommandResult.Tapped(node = null)

        val result = probeResultOf(notes, ClientResult.Answered(Response.Outcome.Success(other)))

        assertEquals(ProbeResult.Alive(LiveApp(notes, AppInfo.Unknown)), result)
    }

    @Test
    fun `marks the app stale when the connection is refused`() {
        val result = probeResultOf(notes, ClientResult.Refused("Connection refused"))

        assertEquals(ProbeResult.Stale(notes), result)
    }

    @Test
    fun `keeps the app as unresponsive when it gave no usable answer`() {
        val result = probeResultOf(notes, ClientResult.Unreachable("Read timed out"))

        assertEquals(ProbeResult.Unresponsive(LiveApp(notes, AppInfo.Unknown), "Read timed out"), result)
    }
}
