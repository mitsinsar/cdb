package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val NO_WAIT_MS = 0L

class ConnectorTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val answeringInfo = answering(CommandResult.InfoResult("0.2.0", windowCount = 1))
    private var nowMs = 0L
    private var pauseCount = 0

    @Test
    fun `connects to the only running app`() {
        writePortFile(home, notes)

        val app = connector().connect(null, NO_WAIT_MS)

        assertEquals(listOf("Notes", "101", "0.2.0"), listOf(app.name, app.pid.toString(), app.agentVersion))
    }

    @Test
    fun `connects to an app by name`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val app = connector().connect("Mail", NO_WAIT_MS)

        assertEquals(mail.pid, app.pid)
    }

    @Test
    fun `connects to an app by pid`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val app = connector().connect("101", NO_WAIT_MS)

        assertEquals("Notes", app.name)
    }

    @Test
    fun `throws no app when none is running`() {
        val error = assertThrows<CdbException.NoApp> { connector().connect(null, NO_WAIT_MS) }

        assertTrue(error.message.orEmpty().contains(PortFileLocation.appsDirectory(home).toString()), error.message)
    }

    @Test
    fun `throws no app naming the running apps when none matches`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val error = assertThrows<CdbException.NoApp> { connector().connect("Demo", NO_WAIT_MS) }

        assertEquals("No running app matches \"Demo\". Running: Notes (pid 101), Mail (pid 202).", error.message)
    }

    @Test
    fun `throws no app when several are running`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val error = assertThrows<CdbException.NoApp> { connector().connect(null, NO_WAIT_MS) }

        val expected = "Several apps are running: Notes (pid 101), Mail (pid 202). Pass a name or pid to Cdb.connect."
        assertEquals(expected, error.message)
    }

    @Test
    fun `waits for an app that appears within the timeout`() {
        val connector = connector(onPause = { if (pauseCount == 2) writePortFile(home, notes) })

        val app = connector.connect(null, timeoutMs = 1_000L)

        assertEquals(listOf("Notes", "2"), listOf(app.name, pauseCount.toString()))
    }

    @Test
    fun `gives up at the timeout with the last reason`() {
        val connector = connector(onPause = { if (pauseCount == 1) writeNotesAndMail() })

        val error = assertThrows<CdbException.NoApp> { connector.connect(null, timeoutMs = 250L) }

        assertEquals(listOf(true, 300L), listOf(error.message.orEmpty().startsWith("Several apps"), nowMs))
    }

    @Test
    fun `throws unreachable when the agent does not answer info`() {
        writePortFile(home, notes)
        val refusing =
            Connector(
                directory(),
                { _, _, _ -> ClientResult.Refused(CONNECTION_REFUSED) },
                ConnectTiming({ nowMs }, {}),
            )

        val error = assertThrows<CdbException.Unreachable> { refusing.connect(null, NO_WAIT_MS) }

        assertEquals("Could not reach Notes (pid 101): $CONNECTION_REFUSED", error.message)
    }

    @Test
    fun `throws refused when the agent refuses info`() {
        writePortFile(home, notes)
        val unauthorized =
            Connector(
                directory(),
                { _, _, _ -> ClientResult.Answered(Response.Outcome.Failure(AgentError.Unauthorized)) },
                ConnectTiming({ nowMs }, {}),
            )

        val error = assertThrows<CdbException.Refused> { unauthorized.connect(null, NO_WAIT_MS) }

        assertEquals(AgentError.Unauthorized, error.error)
    }

    private fun writeNotesAndMail() {
        writePortFile(home, notes)
        writePortFile(home, mail)
    }

    private fun connector(onPause: () -> Unit = {}): Connector =
        Connector(
            directory(),
            answeringInfo,
            ConnectTiming({ nowMs }) { pauseMs ->
                nowMs += pauseMs
                pauseCount += 1
                onPause()
            },
        )

    private fun directory() = allAliveAppDirectory(home)

    private fun answering(result: CommandResult): (PortFile, Command, Long) -> ClientResult =
        { _, _, _ -> ClientResult.Answered(Response.Outcome.Success(result)) }

    private companion object {
        const val CONNECTION_REFUSED = "could not talk to the agent: Connection refused"
    }
}
