package com.mitsinsar.cdb.cli.clipboard

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.ClipboardText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_GET
import com.mitsinsar.cdb.protocol.request.COMMAND_CLIPBOARD_SET
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val SECRET = "zebra-secret-42"
private val CLIPBOARD_COMMANDS = SLICE_ONE_COMMANDS + listOf(COMMAND_CLIPBOARD_GET, COMMAND_CLIPBOARD_SET)

class ClipboardCommandsTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val sent = mutableListOf<Command>()
    private var agentInfo = CommandResult.InfoResult("0.4.0", windowCount = 1, CLIPBOARD_COMMANDS)

    @Test
    fun `prints the clipboard without a trailing newline when piped`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "get"), isTerminal = false) { answered(CommandResult.ClipboardText("hi")) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("hi", result.stdout)
    }

    @Test
    fun `prints the clipboard with a newline when stdout is a terminal`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "get"), isTerminal = true) { answered(CommandResult.ClipboardText("hi")) }

        assertEquals("hi\n", result.stdout)
    }

    @Test
    fun `prints nothing and exits zero when the clipboard holds no text`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "get"), isTerminal = true) { answered(CommandResult.ClipboardText(null)) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("", result.stdout)
    }

    @Test
    fun `prints nothing and exits zero when the clipboard text is empty`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "get"), isTerminal = true) { answered(CommandResult.ClipboardText("")) }

        assertEquals("", result.stdout)
    }

    @Test
    fun `prints the protocol result for get when json is asked`() {
        writePortFile(home, notes)
        val clipboard = CommandResult.ClipboardText("hi")

        val result = run(listOf("clipboard", "get", "--json"), isTerminal = false) { answered(clipboard) }

        assertEquals(CommandResultCodec.encode(clipboard) + "\n", result.stdout)
    }

    @Test
    fun `sends the text and prints the character count without the text`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "set", SECRET)) { answered(CommandResult.ClipboardWritten) }

        assertEquals(listOf<Command>(Command.ClipboardSet(SECRET)), sent)
        assertEquals("Set the clipboard (15 characters)\n", result.stdout)
        assertNeverShown(result)
    }

    @Test
    fun `counts a character outside the basic plane once`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "set", "😀")) { answered(CommandResult.ClipboardWritten) }

        assertEquals("Set the clipboard (1 character)\n", result.stdout)
    }

    @Test
    fun `prints the protocol result for set when json is asked`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "set", "hi", "--json")) { answered(CommandResult.ClipboardWritten) }

        assertEquals(CommandResultCodec.encode(CommandResult.ClipboardWritten) + "\n", result.stdout)
    }

    @Test
    fun `exits two for empty text`() {
        val result = run(listOf("clipboard", "set", "")) { answered(CommandResult.ClipboardWritten) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(ClipboardText.EMPTY_TEXT), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `sends a text that starts with a dash after a double dash`() {
        writePortFile(home, notes)

        run(listOf("clipboard", "set", "--", "-x")) { answered(CommandResult.ClipboardWritten) }

        assertEquals(listOf<Command>(Command.ClipboardSet("-x")), sent)
    }

    @Test
    fun `exits two for a text that starts with -h`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "set", "-hh")) { answered(CommandResult.ClipboardWritten) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(ClipboardText.UNKNOWN_OPTION), "Stderr: ${result.stderr}")
    }

    @Test
    fun `keeps the text out of a refusal`() {
        writePortFile(home, notes)

        val result = run(listOf("clipboard", "set", SECRET)) { failed(AgentError.Internal("The clipboard is busy")) }

        assertEquals(ExitCode.AGENT_ERROR.value, result.statusCode)
        assertNeverShown(result)
    }

    @Test
    fun `keeps the text out of an extra argument error`() {
        val result = run(listOf("clipboard", "set", SECRET, "more")) { answered(CommandResult.ClipboardWritten) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(ClipboardText.EXTRA_ARGUMENT), "Stderr: ${result.stderr}")
        assertFalse(result.output.contains("more"), "Output: ${result.output}")
    }

    @Test
    fun `keeps the text out of an unknown option error`() {
        val result = run(listOf("clipboard", "set", "--$SECRET")) { answered(CommandResult.ClipboardWritten) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertNeverShown(result)
    }

    @Test
    fun `exits two when no subcommand is given`() {
        val result = run(listOf("clipboard")) { answered(CommandResult.ClipboardWritten) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
    }

    @Test
    fun `says the agent is too old for get`() {
        writePortFile(home, notes)
        agentInfo = CommandResult.InfoResult("0.3.0", windowCount = 1, SLICE_ONE_COMMANDS)

        val result = run(listOf("clipboard", "get")) { answered(CommandResult.ClipboardText("hi")) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected =
            "The agent in Notes (pid 101) is older and doesn't support clipboardGet; relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `says the agent is too old for set`() {
        writePortFile(home, notes)
        agentInfo = CommandResult.InfoResult("0.3.0", windowCount = 1, SLICE_ONE_COMMANDS)

        val result = run(listOf("clipboard", "set", SECRET)) { answered(CommandResult.ClipboardWritten) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertTrue(result.stderr.contains("doesn't support clipboardSet"), "Stderr: ${result.stderr}")
        assertNeverShown(result)
        assertEquals(emptyList<Command>(), sent)
    }

    private fun assertNeverShown(result: CliktCommandTestResult) {
        assertFalse(result.output.contains(SECRET), "Output: ${result.output}")
    }

    private fun run(
        arguments: List<String>,
        isTerminal: Boolean = false,
        answerClipboard: () -> ClientResult,
    ) = CdbCommand()
        .subcommands(
            ClipboardCommand().subcommands(
                ClipboardGetCommand(fakeRunner(answerClipboard), isTerminal),
                ClipboardSetCommand(fakeRunner(answerClipboard)),
            ),
        ).let { command -> command.test(arguments) { argv -> command.parseWithExitCodes(argv) } }

    private fun fakeRunner(answerClipboard: () -> ClientResult) =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, command, _ ->
            when (command) {
                is Command.ClipboardGet, is Command.ClipboardSet -> {
                    sent.add(command)
                    answerClipboard()
                }

                else -> {
                    answered(agentInfo)
                }
            }
        }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

    private fun failed(error: AgentError) = ClientResult.Answered(Response.Outcome.Failure(error))
}
