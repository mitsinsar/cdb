package dev.cdb.cli.shell

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.gesture.GESTURE_INFO
import dev.cdb.cli.gesture.PointerGestureCommand
import dev.cdb.cli.gesture.TAP_KIND
import dev.cdb.cli.gesture.answered
import dev.cdb.cli.gesture.failed
import dev.cdb.cli.input.TypeCommand
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.discovery.DiscoveryText
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.request.COMMAND_TYPE
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val MISSPELLED = "Sav"
private const val TAPPED = "Tapped push button \"Save\" at 60.25,40\n"
private const val START = "cdb shell for Notes. Type help for commands, exit to leave.\n"

private class NestedShellCommand : CliktCommand(name = "shell") {
    override fun run() {
        fail<Unit>("a nested shell ran")
    }
}

private class BrokenCheckCommand : CliktCommand(name = "broken") {
    private val count by option("--count").validate { value -> error("the validator broke on $value") }

    override fun run() {
        fail<Unit>("$commandName ran with ${count.orEmpty()}")
    }
}

class ShellCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val sentTo = mutableListOf<String>()
    private var readCount = 0
    private var nowMs = 0L

    @Test
    fun `prints the start line and runs each line against the app`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val result = shell(listOf("tap Save", "tap Save"), "-a", "Mail")

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("cdb shell for Mail. Type help for commands, exit to leave.\n", result.stderr)
        assertEquals(TAPPED + TAPPED, result.stdout)
        assertEquals(listOf("Mail", "Mail"), sentTo)
    }

    @Test
    fun `says the app does not run yet and starts anyway`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save"), "-a", "Demo")

        val notYet = "No app matches \"Demo\" yet; each line runs as cdb -a Demo <line>.\n"
        assertTrue(result.stderr.startsWith(notYet + "cdb shell for Demo."), result.stderr)
        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `shows the prompt only on a terminal`() {
        writePortFile(home, notes)

        val onTerminal = shell(listOf("tap Save"), isTerminal = true)
        val piped = shell(listOf("tap Save"), isTerminal = false)

        assertEquals("${START}cdb Notes> cdb Notes> \n", onTerminal.stderr)
        assertEquals(START, piped.stderr)
    }

    @Test
    fun `ends the prompt's line at the end of input on a terminal`() {
        writePortFile(home, notes)

        val result = shell(emptyList(), isTerminal = true)

        assertEquals("${START}cdb Notes> \n", result.stderr)
    }

    @Test
    fun `shows the last failing exit code in the prompt`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap $MISSPELLED", "tap Save"), isTerminal = true)

        assertTrue(result.stderr.startsWith(START + "cdb Notes> No element"), result.stderr)
        assertTrue(result.stderr.endsWith("\ncdb Notes (exit 1)> cdb Notes> \n"), result.stderr)
    }

    @Test
    fun `ends with zero on exit`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap $MISSPELLED", "exit", "tap Save"))

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(listOf("Notes"), sentTo)
        assertEquals(2, readCount)
    }

    @Test
    fun `ends with zero at the end of input`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap $MISSPELLED"))

        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `refuses a nested shell and keeps going`() {
        writePortFile(home, notes)

        val result = shell(listOf("shell", "tap Save"), isTerminal = true)

        assertTrue(result.stderr.contains("shell cannot run inside the shell.\ncdb Notes (exit 2)> "), result.stderr)
        assertEquals(listOf("Notes"), sentTo)
    }

    @Test
    fun `reports an unclosed quote and keeps going`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap \"Save", "tap Save"))

        assertEquals(START + "The quote opened at column 5 is never closed.\n", result.stderr)
        assertEquals(TAPPED, result.stdout)
    }

    @Test
    fun `reports a check that broke and keeps going`() {
        writePortFile(home, notes)

        val result = shell(listOf("broken --count 3", "tap Save"))

        assertTrue(result.stderr.contains("the validator broke on 3"), result.stderr)
        assertEquals(TAPPED, result.stdout)
    }

    @Test
    fun `prints the root help and the shell's words for help`() {
        writePortFile(home, notes)

        val root = shell(listOf("help"))
        val tap = shell(listOf("help tap"))

        assertTrue(root.stdout.startsWith("Usage: cdb [<options>] <command> [<args>]..."), root.stdout)
        assertTrue(root.stdout.endsWith(ShellText.OWN_WORDS + "\n"), root.stdout)
        assertTrue(tap.stdout.startsWith("Usage: cdb tap [<options>] [<text>]"), tap.stdout)
        assertFalse(tap.stdout.contains(ShellText.OWN_WORDS), tap.stdout)
    }

    @Test
    fun `runs each line with json when asked`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save"), "--json")

        assertEquals(CommandResultCodec.encode(CommandResult.Tapped(sampleNode(name = "Save"))) + "\n", result.stdout)
    }

    @Test
    fun `exits three without a prompt when no app can be chosen`() {
        val result = shell(listOf("tap Save"), isTerminal = true)

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertEquals(DiscoveryText.noAppRunning(home) + "\n", result.stderr)
        assertEquals(0, readCount)
    }

    @Test
    fun `lists the lines run so far`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save", "help", "type zebra-secret-42 --into Search", "history"))

        assertTrue(result.stdout.endsWith("  1  tap Save\n  2  type (text hidden)\n"), result.stdout)
        assertFalse(result.stdout.contains("zebra-secret-42"), result.stdout)
    }

    @Test
    fun `keeps typed text out of the history when a line is mistyped`() {
        writePortFile(home, notes)

        val result = shell(listOf("typ zebra-secret-42 --into Search", "history"))

        assertTrue(result.stdout.endsWith("  1  unusable line (text hidden)\n"), result.stdout)
        assertFalse(result.stdout.contains("zebra-secret-42"), result.stdout)
    }

    @Test
    fun `runs an entry again and echoes its label`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save", "!1"))

        assertEquals(START + "tap Save\n", result.stderr)
        assertEquals(TAPPED + TAPPED, result.stdout)
        assertEquals(listOf("Notes", "Notes"), sentTo)
    }

    @Test
    fun `adds a rerun to the history`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save", "!1", "history"))

        assertTrue(result.stdout.endsWith("  1  tap Save\n  2  tap Save\n"), result.stdout)
    }

    @Test
    fun `reports a missing entry and keeps going`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save", "tap Save", "tap Save", "tap Save", "!9", "tap Save"), isTerminal = true)

        assertTrue(result.stderr.contains("No line 9 in the history; it has 4.\ncdb Notes (exit 2)> "), result.stderr)
        assertEquals(5, sentTo.size)
    }

    @Test
    fun `reports a missing entry when its number is too large for a line count`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save", "!99999999999"))

        assertEquals(START + "No line 99999999999 in the history; it has 1.\n", result.stderr)
    }

    @Test
    fun `leaves out lines that did not split`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap \"Save", "tap Save", "history"))

        assertTrue(result.stdout.endsWith(TAPPED + "  1  tap Save\n"), result.stdout)
    }

    private fun shell(
        lines: List<String>,
        vararg options: String,
        isTerminal: Boolean = false,
    ): CliktCommandTestResult {
        val remaining = ArrayDeque(lines)
        val source =
            LineSource {
                readCount += 1
                remaining.removeFirstOrNull()
            }
        val setup = ShellSetup(::stepTree, source, isTerminal, ::advanceClock)
        val command = CdbCommand().subcommands(ShellCommand(allAliveAppDirectory(home), setup))
        return command.test(listOf("shell") + options) { argv -> command.parseWithExitCodes(argv) }
    }

    private fun stepTree(): CliktCommand =
        CdbCommand().subcommands(
            PointerGestureCommand(fakeRunner(), TAP_KIND),
            TypeCommand(fakeRunner()),
            NestedShellCommand(),
            BrokenCheckCommand(),
        )

    private fun advanceClock(): Long {
        nowMs += 1
        return nowMs
    }

    private fun fakeRunner() =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { app, command, _ ->
            when (command) {
                is Command.Tap -> tapAnswer(app.name, command)
                is Command.Type -> answered(CommandResult.Typed(null, 1))
                else -> answered(GESTURE_INFO.copy(commands = GESTURE_INFO.commands + COMMAND_TYPE))
            }
        }

    private fun tapAnswer(
        appName: String,
        command: Command.Tap,
    ): ClientResult {
        sentTo += appName
        val text = (command.target as? TapTarget.ByText)?.text
        if (text == MISSPELLED) return failed(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT))
        return answered(CommandResult.Tapped(sampleNode(name = "Save")))
    }
}
