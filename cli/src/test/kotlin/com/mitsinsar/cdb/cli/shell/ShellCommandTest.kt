package com.mitsinsar.cdb.cli.shell

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.gesture.NO_PROGRESS
import com.mitsinsar.cdb.cli.gesture.PointerGestureCommand
import com.mitsinsar.cdb.cli.gesture.TAP_KIND
import com.mitsinsar.cdb.cli.input.TypeCommand
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.selection.noDiagnosis
import com.mitsinsar.cdb.cli.step.BrokenValidatorCommand
import com.mitsinsar.cdb.cli.step.FakeStepAgent
import com.mitsinsar.cdb.cli.step.MISSPELLED_SAVE
import com.mitsinsar.cdb.cli.step.TAPPED_SAVE
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val START = "cdb shell for Notes. Type help for commands, exit to leave.\n"

private class NestedShellCommand : CliktCommand(name = "shell") {
    override fun run() {
        fail<Unit>("a nested shell ran")
    }
}

private class NeverInspectCommand : CliktCommand(name = "inspect") {
    override fun run() {
        fail<Unit>("inspect ran inside the shell")
    }
}

class ShellCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val agent by lazy { FakeStepAgent(home) }
    private val sentTo: List<String> get() = agent.sent.map { sent -> sent.app }
    private var readCount = 0
    private var nowMs = 0L

    @Test
    fun `prints the start line and runs each line against the app`() {
        writePortFile(home, notes)
        writePortFile(home, mail)

        val result = shell(listOf("tap Save", "tap Save"), "-a", "Mail")

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("cdb shell for Mail. Type help for commands, exit to leave.\n", result.stderr)
        assertEquals(TAPPED_SAVE + TAPPED_SAVE, result.stdout)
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

        val result = shell(listOf("tap $MISSPELLED_SAVE", "tap Save"), isTerminal = true)

        assertTrue(result.stderr.startsWith(START + "cdb Notes> No element"), result.stderr)
        assertTrue(result.stderr.endsWith("\ncdb Notes (exit 1)> cdb Notes> \n"), result.stderr)
    }

    @Test
    fun `ends with zero on exit`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap $MISSPELLED_SAVE", "exit", "tap Save"))

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(listOf("Notes"), sentTo)
        assertEquals(2, readCount)
    }

    @Test
    fun `ends with zero at the end of input`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap $MISSPELLED_SAVE"))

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
    fun `refuses inspect and keeps going`() {
        writePortFile(home, notes)

        val result = shell(listOf("inspect", "tap Save"), isTerminal = true)

        assertTrue(result.stderr.contains("inspect cannot run inside the shell.\ncdb Notes (exit 2)> "), result.stderr)
        assertEquals(listOf("Notes"), sentTo)
    }

    @Test
    fun `reports a bad variable name with its column`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap \${1x}"))

        val refusal = "Column 5: \${1x} is not a variable name: use letters, digits and _ , not starting with a digit."
        assertEquals(START + refusal + "\n", result.stderr)
    }

    @Test
    fun `reports an unclosed quote and keeps going`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap \"Save", "tap Save"))

        assertEquals(START + "The quote opened at column 5 is never closed.\n", result.stderr)
        assertEquals(TAPPED_SAVE, result.stdout)
    }

    @Test
    fun `reports a check that broke and keeps going`() {
        writePortFile(home, notes)

        val result = shell(listOf("broken --count 3", "tap Save"))

        assertTrue(result.stderr.contains("the validator broke on 3"), result.stderr)
        assertEquals(TAPPED_SAVE, result.stdout)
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

        assertTrue(result.stdout.endsWith("  1  unusable line (hidden)\n"), result.stdout)
        assertFalse(result.stdout.contains("zebra-secret-42"), result.stdout)
    }

    @Test
    fun `runs an entry again and echoes its label`() {
        writePortFile(home, notes)

        val result = shell(listOf("tap Save", "!1"))

        assertEquals(START + "tap Save\n", result.stderr)
        assertEquals(TAPPED_SAVE + TAPPED_SAVE, result.stdout)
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

        assertTrue(result.stdout.endsWith(TAPPED_SAVE + "  1  tap Save\n"), result.stdout)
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
        val setup = ShellSetup(::stepTree, source, isTerminal, ::advanceClock, noDiagnosis)
        val command = CdbCommand().subcommands(ShellCommand(allAliveAppDirectory(home), setup))
        return command.test(listOf("shell") + options) { argv -> command.parseWithExitCodes(argv) }
    }

    private fun stepTree(): CliktCommand =
        CdbCommand().subcommands(
            PointerGestureCommand(agent.runner(), TAP_KIND, NO_PROGRESS),
            TypeCommand(agent.runner(), NO_PROGRESS),
            NestedShellCommand(),
            NeverInspectCommand(),
            BrokenValidatorCommand(),
        )

    private fun advanceClock(): Long {
        nowMs += 1
        return nowMs
    }
}
