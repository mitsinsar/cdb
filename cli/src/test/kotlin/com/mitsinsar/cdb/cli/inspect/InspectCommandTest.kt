package com.mitsinsar.cdb.cli.inspect

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.inspector.InspectorHandle
import com.mitsinsar.cdb.inspector.InspectorSetup
import com.mitsinsar.cdb.inspector.InspectorStart
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val ADDRESS = "http://127.0.0.1:53121/#token=abc"
private const val PORT = 53121

class InspectCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val events = mutableListOf<String>()
    private val opened = mutableListOf<String>()
    private val starts = mutableListOf<InspectorSetup>()
    private val inspector =
        object : InspectorHandle {
            override val url = ADDRESS
            override val port = PORT

            override fun close() {
                events.add("close")
            }
        }
    private var agent: (Command) -> ClientResult = { answered(inspectableInfo) }
    private var opener: (String) -> BrowserOpen = { url ->
        opened.add(url)
        BrowserOpen.Opened
    }
    private var start: (InspectorSetup) -> InspectorStart = { InspectorStart.Started(inspector) }

    @Test
    fun `prints the address and opens it`() {
        writePortFile(home, notes)

        val result = inspect(listOf("inspect"))

        assertEquals(0, result.statusCode)
        assertEquals("$ADDRESS\n", result.stdout)
        assertEquals(listOf(ADDRESS), opened)
    }

    @Test
    fun `does not open a browser with no open`() {
        writePortFile(home, notes)

        inspect(listOf("inspect", "--no-open"))

        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun `warns and carries on when the browser cannot open`() {
        writePortFile(home, notes)

        opener = { BrowserOpen.Failed("no browser") }

        val result = inspect(listOf("inspect"))

        assertEquals(0, result.statusCode)
        assertEquals(
            "Could not open a browser (no browser). Open the address above yourself.\n" +
                "Inspecting Notes (pid 101). Press Ctrl-C to stop.\n",
            result.stderr,
        )
    }

    @Test
    fun `prints json when asked`() {
        writePortFile(home, notes)

        val result = inspect(listOf("inspect", "--no-open", "--json"))

        assertEquals("""{"url":"$ADDRESS","port":53121,"app":"Notes","pid":101}""" + "\n", result.stdout)
    }

    @Test
    fun `says how to stop on stderr`() {
        writePortFile(home, notes)

        val result = inspect(listOf("inspect", "--no-open"))

        assertEquals("Inspecting Notes (pid 101). Press Ctrl-C to stop.\n", result.stderr)
    }

    @Test
    fun `exits three when no app is running`() {
        val result = inspect(listOf("inspect", "--no-open"))

        assertEquals(3, result.statusCode)
        assertEquals(emptyList<InspectorSetup>(), starts)
    }

    @Test
    fun `exits three when the agent is too old`() {
        writePortFile(home, notes)

        agent = { answered(oldInfo) }

        val result = inspect(listOf("inspect", "--no-open"))

        assertEquals(3, result.statusCode)
        assertEquals(
            "The agent in Notes (pid 101) is older and doesn't support inspect; relaunch it with cdb launch\n",
            result.stderr,
        )
    }

    @Test
    fun `exits four when the server cannot start`() {
        writePortFile(home, notes)

        start = { InspectorStart.Failed("Address in use") }

        val result = inspect(listOf("inspect", "--no-open"))

        assertEquals(4, result.statusCode)
        assertEquals("Could not start the inspector's web server on 127.0.0.1: Address in use.\n", result.stderr)
    }

    @Test
    fun `closes the inspector when stopped`() {
        writePortFile(home, notes)

        inspect(listOf("inspect", "--no-open"))

        assertEquals(listOf("stop", "close"), events)
    }

    @Test
    fun `passes the window flag as the first window`() {
        writePortFile(home, notes)

        inspect(listOf("inspect", "--no-open", "-w", "1"))

        assertEquals(WindowSelector.ByIndex(1), starts.single().session.initialWindow)
    }

    private fun inspect(arguments: List<String>): CliktCommandTestResult {
        val setup =
            InspectSetup(
                runner = runnerAnswering(home, agent),
                start = { inspectorSetup ->
                    starts.add(inspectorSetup)
                    start(inspectorSetup)
                },
                openBrowser = opener,
                awaitStop = { events.add("stop") },
            )
        val command = CdbCommand().subcommands(InspectCommand(setup))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
