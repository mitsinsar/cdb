package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.PasteText
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.gesture.NO_PROGRESS
import com.mitsinsar.cdb.cli.marks.Mark
import com.mitsinsar.cdb.cli.marks.MarkSet
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_PASTE
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val SECRET = "zebra-secret-42"

class PasteCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val search = sampleNode(name = "Search").copy(role = "text")
    private val pasteInfo = CommandResult.InfoResult("0.4.0", windowCount = 1, SLICE_ONE_COMMANDS + COMMAND_PASTE)
    private val sentPastes = mutableListOf<Command.Paste>()
    private val marks = MemoryMarkStore()
    private var agentInfo = pasteInfo

    @Test
    fun `prints the character count and the target`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", "hello", "--into", "Search")) { pasted(search, 5) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("Pasted 5 characters into text \"Search\"\n", result.stdout)
    }

    @Test
    fun `sends the wait that is given when pasting into an element`() {
        writePortFile(home, notes)

        run(listOf("paste", "hello", "--into", "Search", "--wait", "1500ms")) { pasted(search, 5) }

        assertEquals(listOf(1_500L), sentPastes.map { paste -> paste.targetWaitMs })
    }

    @Test
    fun `pastes into the focused element with --wait 0`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", "hello", "--wait", "0")) { pasted(search, 5) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(listOf(0L), sentPastes.map { paste -> paste.targetWaitMs })
    }

    @Test
    fun `refuses --wait without a target for paste`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", "hello", "--wait", "3s")) { pasted(search, 5) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(
            result.stderr.contains("--wait needs a target: add --into, --into-tag or --into-mark"),
            result.stderr,
        )
    }

    @Test
    fun `prints only the character count without a target`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", "a")) { pasted(node = null, characterCount = 1) }

        assertEquals("Pasted 1 character\n", result.stdout)
    }

    @Test
    fun `prints the protocol result when json is asked`() {
        writePortFile(home, notes)
        val pasted = CommandResult.Pasted(search, characterCount = 5)

        val result = run(listOf("paste", "hello", "--json")) { answered(pasted) }

        assertEquals(CommandResultCodec.encode(pasted) + "\n", result.stdout)
    }

    @Test
    fun `sends the text with a contains target, window and no restore`() {
        writePortFile(home, notes)

        run(listOf("paste", "hi", "--into", "Sea", "--contains", "--index", "1", "-w", "Main", "--no-restore")) {
            pasted(search, 2)
        }

        val target = TapTarget.ByText("Sea", TextMatch.CONTAINS, index = 1)
        val expected =
            Command.Paste(
                "hi",
                target,
                WindowSelector.ByTitle("Main"),
                restore = false,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf(expected), sentPastes)
    }

    @Test
    fun `restores the clipboard when no-restore is not given`() {
        writePortFile(home, notes)

        run(listOf("paste", "hi", "--into-tag", "search")) { pasted(search, 2) }

        val expected =
            Command.Paste(
                "hi",
                TapTarget.ByTag("search", index = null),
                null,
                restore = true,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf(expected), sentPastes)
    }

    @Test
    fun `sends no target when none is given`() {
        writePortFile(home, notes)

        run(listOf("paste", "hi")) { pasted(node = null, characterCount = 2) }

        assertEquals(listOf(Command.Paste("hi", target = null, window = null, restore = true)), sentPastes)
    }

    @Test
    fun `pastes into the element chosen by role and regex`() {
        writePortFile(home, notes)
        agentInfo = pasteInfo.copy(features = SELECTOR_FEATURES)

        run(listOf("paste", "hi", "--into", "^Sea", "--regex", "--role", "text")) { pasted(search, 2) }

        val target = TapTarget.ByText("^Sea", TextMatch.REGEX, index = null, role = "text")
        assertEquals(
            listOf(Command.Paste("hi", target, window = null, restore = true, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            sentPastes,
        )
    }

    @Test
    fun `sends a text that starts with a dash after a double dash`() {
        writePortFile(home, notes)

        run(listOf("paste", "--", "-x")) { pasted(node = null, characterCount = 2) }

        assertEquals(listOf(Command.Paste("-x", target = null, window = null, restore = true)), sentPastes)
    }

    @Test
    fun `exits two for empty text`() {
        val result = run(listOf("paste", "")) { pasted(node = null, characterCount = 0) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(PasteText.EMPTY_TEXT), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Paste>(), sentPastes)
    }

    @Test
    fun `exits two for a text that starts with -h`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", "-hh")) { pasted(node = null, characterCount = 3) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(PasteText.UNKNOWN_OPTION), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when both into and into-tag are given`() {
        val result = run(listOf("paste", "hi", "--into", "Search", "--into-tag", "search")) { pasted(search, 2) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("at most one of --into and --into-tag"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `never prints the pasted text`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", SECRET, "--into", "Password")) { pasted(search, SECRET.length) }

        assertNeverShown(result)
    }

    @Test
    fun `keeps the pasted text out of a refusal`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", SECRET)) { failed(AgentError.BadRequest("No element has keyboard focus")) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertNeverShown(result)
    }

    @Test
    fun `keeps the pasted text out of an internal error`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", SECRET)) { failed(AgentError.Internal("The clipboard was not put back")) }

        assertEquals(ExitCode.AGENT_ERROR.value, result.statusCode)
        assertNeverShown(result)
    }

    @Test
    fun `keeps the pasted text out of a missing element error`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", SECRET, "--into", "Nope")) { failed(AgentError.NotFound(emptyList())) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertNeverShown(result)
    }

    @Test
    fun `keeps the pasted text out of a flag combination error`() {
        val result = run(listOf("paste", SECRET, "--into", "Password", "--into-tag", "password")) { pasted(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertNeverShown(result)
    }

    @Test
    fun `keeps the pasted text out of an extra argument error`() {
        val result = run(listOf("paste", "hunter2", "secret")) { pasted(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(PasteText.EXTRA_ARGUMENT), "Stderr: ${result.stderr}")
        assertFalse(result.output.contains("secret"), "Output: ${result.output}")
    }

    @Test
    fun `keeps a text that looks like an option out of the error`() {
        val result = run(listOf("paste", "--$SECRET")) { pasted(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertNeverShown(result)
    }

    @Test
    fun `says the agent is too old for paste`() {
        writePortFile(home, notes)
        agentInfo = CommandResult.InfoResult("0.3.0", windowCount = 1, SLICE_ONE_COMMANDS)

        val result = run(listOf("paste", SECRET)) { pasted(node = null, characterCount = 1) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected = "The agent in Notes (pid 101) is older and doesn't support paste; relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command.Paste>(), sentPastes)
    }

    @Test
    fun `exits three naming the role flag when the agent has no role selector`() {
        writePortFile(home, notes)

        val result = run(listOf("paste", SECRET, "--role", "text")) { pasted(search, 1) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected = "The agent in Notes (pid 101) is older and doesn't support --role; relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command.Paste>(), sentPastes)
    }

    @Test
    fun `pastes into a numbered element`() {
        writePortFile(home, notes)
        val searchElement = MarkedElement("text", "Search", null, 0, search.bounds)
        marks.save(notes, MarkSet(0, listOf(Mark(1, searchElement))))
        agentInfo = pasteInfo.copy(features = listOf(FEATURE_SELECTOR_MARK))

        run(listOf("paste", "hi", "--into-mark", "1")) { answered(CommandResult.Pasted(search, 2)) }

        val expected =
            Command.Paste(
                "hi",
                TapTarget.ByMark(1, searchElement),
                null,
                restore = true,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf(expected), sentPastes)
    }

    private fun assertNeverShown(result: CliktCommandTestResult) {
        assertFalse(result.output.contains(SECRET), "Output: ${result.output}")
    }

    private fun run(
        arguments: List<String>,
        answerPaste: () -> ClientResult,
    ) = CdbCommand()
        .subcommands(PasteCommand(fakeRunner(answerPaste), NO_PROGRESS))
        .let { command -> command.test(arguments) { argv -> command.parseWithExitCodes(argv) } }

    private fun fakeRunner(answerPaste: () -> ClientResult) =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks)) { _, command, _ ->
            when (command) {
                is Command.Paste -> {
                    sentPastes.add(command)
                    answerPaste()
                }

                else -> {
                    answered(agentInfo)
                }
            }
        }

    private fun pasted(
        node: UiNode?,
        characterCount: Int,
    ) = answered(CommandResult.Pasted(node, characterCount))

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

    private fun failed(error: AgentError) = ClientResult.Answered(Response.Outcome.Failure(error))
}
