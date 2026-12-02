package dev.cdb.cli.window

import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.writePortFile
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.COMMAND_WINDOW
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val TIMEOUT_MS = 5_000L

class WindowCloserTest {
    @TempDir
    lateinit var home: Path

    private val dialog = SAVE_DIALOG.copy(title = "Dialog")
    private val byTitle = WindowSelector.ByTitle("Dialog")
    private val waits = mutableListOf<Pair<Long, Long>>()
    private val removed = mutableListOf<PortFile>()
    private val events = mutableListOf<String>()
    private var closeAnswer: ClientResult = answered(CommandResult.WindowClosed(dialog, isClosed = true))
    private var info = WINDOW_INFO
    private var hasExited = true
    private var isPortFileLeft = false

    @Test
    fun `reports a closed window`() {
        val outcome = closer().close(null, byTitle, TIMEOUT_MS)

        assertEquals(WindowCloseOutcome.Closed(SAMPLE_APP, dialog, hasAppExited = false), outcome)
        assertEquals(emptyList<Pair<Long, Long>>(), waits)
    }

    @Test
    fun `reports waiting for the app before the close is sent`() {
        closer().close(null, byTitle, TIMEOUT_MS)

        assertEquals(listOf("waiting for ${SAMPLE_APP.pid}", "sent close"), events)
    }

    @Test
    fun `reports no waiting when the agent cannot close windows`() {
        info = WINDOW_INFO.copy(commands = WINDOW_INFO.commands - COMMAND_WINDOW)

        val outcome = closer().close(null, byTitle, TIMEOUT_MS)

        assertEquals(ExitCode.NO_APP, (outcome as WindowCloseOutcome.Refused).failure.exitCode)
        assertEquals(emptyList<String>(), events)
    }

    @Test
    fun `reports a window still open after the timeout`() {
        closeAnswer = answered(CommandResult.WindowClosed(dialog, isClosed = false))

        val outcome = closer().close(null, byTitle, TIMEOUT_MS)

        assertEquals(WindowCloseOutcome.StillOpen(SAMPLE_APP, dialog, TIMEOUT_MS), outcome)
    }

    @Test
    fun `reports the app exited when the answer was lost and the process ended`() {
        closeAnswer = ClientResult.Unreachable("the agent closed the connection")

        val outcome = closer().close(null, null, TIMEOUT_MS)

        assertEquals(WindowCloseOutcome.Closed(SAMPLE_APP, window = null, hasAppExited = true), outcome)
        assertEquals(listOf(SAMPLE_APP.pid to TIMEOUT_MS), waits)
        assertEquals(emptyList<PortFile>(), removed)
    }

    @Test
    fun `removes the port file the exited app left`() {
        closeAnswer = ClientResult.Unreachable("the agent closed the connection")
        isPortFileLeft = true

        closer().close(null, null, TIMEOUT_MS)

        assertEquals(listOf(SAMPLE_APP), removed)
    }

    @Test
    fun `reports the app exited without waiting when its shutdown removed the port file`() {
        closeAnswer = ClientResult.Unreachable("the agent closed the connection")
        hasExited = false

        val outcome = closer().close(null, null, timeoutMs = 0)

        assertEquals(WindowCloseOutcome.Closed(SAMPLE_APP, window = null, hasAppExited = true), outcome)
        assertEquals(listOf(SAMPLE_APP.pid to 0L), waits)
    }

    @Test
    fun `fails as unreachable when the answer was lost and the process lives on`() {
        closeAnswer = ClientResult.Unreachable("the agent closed the connection")
        hasExited = false
        isPortFileLeft = true

        val outcome = closer().close(null, null, TIMEOUT_MS) as WindowCloseOutcome.Refused

        assertEquals(ExitCode.NO_APP, outcome.failure.exitCode)
        assertEquals(
            "Could not reach SampleAppKt (pid 4812): the agent closed the connection. " +
                "Check that the app is still running; cdb devices lists the apps that answer.",
            outcome.failure.message,
        )
        assertEquals(emptyList<PortFile>(), removed)
    }

    private fun closer(): WindowCloser {
        writePortFile(home, SAMPLE_APP)
        val runner =
            CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, command, _ ->
                if (command == Command.Info) return@CommandRunner answered(info)
                events.add("sent close")
                closeAnswer
            }
        val awaitExit = { pid: Long, timeoutMs: Long ->
            waits.add(pid to timeoutMs)
            hasExited
        }
        val reportWaiting = { app: PortFile -> events += "waiting for ${app.pid}" }
        val tools = WindowCloseTools(runner, awaitExit, { isPortFileLeft }, { app -> removed.add(app) }, reportWaiting)
        return WindowCloser(tools)
    }
}
