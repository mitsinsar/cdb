package dev.cdb.cli.info

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.cli.window.SAMPLE_APP
import dev.cdb.cli.window.WINDOW_INFO
import dev.cdb.cli.window.WindowCommandHarness
import dev.cdb.cli.window.answered
import dev.cdb.cli.window.failed
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.discovery.DiscoveryText
import dev.cdb.protocol.request.COMMAND_PROCESS
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val NO_MANAGEMENT =
    "This app's Java runtime has no java.management module, so cdb cannot read its memory, threads or CPU."

class InfoCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy {
        WindowCommandHarness(home) { runner -> listOf(InfoCommand(runner)) }.apply {
            info = WINDOW_INFO.copy(commands = WINDOW_INFO.commands + COMMAND_PROCESS)
        }
    }

    @Test
    fun `prints the process facts`() {
        val run = harness.run(listOf("info")) { answered(SAMPLE_REPORT) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals(InfoPrinter.text(processViewOf(SAMPLE_APP, SAMPLE_REPORT)) + "\n", run.result.stdout)
        assertEquals("", run.result.stderr)
    }

    @Test
    fun `prints json when asked`() {
        val run = harness.run(listOf("info", "--json")) { answered(SAMPLE_REPORT) }

        assertTrue(run.result.stdout.startsWith("{\"name\":\"SampleAppKt\",\"pid\":4812,\"agentVersion\":\"0.1.0\","))
        assertTrue(run.result.stdout.endsWith("\"cpu\":{\"recentPercent\":3.1,\"sampleMs\":500,\"totalMs\":18200}}\n"))
    }

    @Test
    fun `asks for threads only with the threads flag`() {
        val plain = harness.run(listOf("info")) { answered(SAMPLE_REPORT) }
        val withThreads = harness.run(listOf("info", "--threads")) { answered(SAMPLE_REPORT) }

        assertEquals(listOf<Command>(Command.ProcessInfo(withThreads = false)), plain.sent)
        assertEquals(listOf<Command>(Command.ProcessInfo(withThreads = true)), withThreads.sent)
    }

    @Test
    fun `exits three when the agent does not know process`() {
        harness.info = WINDOW_INFO

        val run = harness.run(listOf("info")) { answered(SAMPLE_REPORT) }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertEquals(
            "The agent in SampleAppKt (pid 4812) is older and doesn't support process; relaunch it with cdb launch\n",
            run.result.stderr,
        )
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits four when the runtime has no java management`() {
        val run = harness.run(listOf("info")) { failed(AgentError.Internal(NO_MANAGEMENT)) }

        assertEquals(ExitCode.AGENT_ERROR.value, run.result.statusCode)
        assertTrue(NO_MANAGEMENT in run.result.stderr, "Stderr: ${run.result.stderr}")
        assertEquals("", run.result.stdout)
    }

    @Test
    fun `exits three when no app is running`() {
        val setup = RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())
        val runner = CommandRunner(setup) { _, _, _ -> error("No app should be asked") }
        val root = CdbCommand().subcommands(InfoCommand(runner))

        val result = root.test(listOf("info")) { argv -> root.parseWithExitCodes(argv) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertEquals(DiscoveryText.noAppRunning(home) + "\n", result.stderr)
    }

    @Test
    fun `has help with an example`() {
        val run = harness.run(listOf("info", "--help")) { answered(SAMPLE_REPORT) }

        assertTrue(InfoText.HELP in run.result.stdout, "Help: ${run.result.stdout}")
        assertTrue("Example: cdb info -a MyApp --threads" in run.result.stdout, "Help: ${run.result.stdout}")
        assertTrue("--threads" in run.result.stdout, "Help: ${run.result.stdout}")
    }
}
