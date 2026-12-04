package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.InputText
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
import com.mitsinsar.cdb.protocol.request.COMMAND_KEY
import com.mitsinsar.cdb.protocol.request.COMMAND_TYPE
import com.mitsinsar.cdb.protocol.request.COMMAND_WAIT
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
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

class TypeCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val search = sampleNode(name = "Search").copy(role = "text")
    private val typingCommands = SLICE_ONE_COMMANDS + COMMAND_WAIT + COMMAND_TYPE + COMMAND_KEY
    private val typingInfo = CommandResult.InfoResult("0.3.0", windowCount = 1, typingCommands)
    private val sentTypes = mutableListOf<Command.Type>()
    private val marks = MemoryMarkStore()
    private val searchElement = MarkedElement("text", "Search", null, 0, search.bounds)
    private val clearingInfo = typingInfo.copy(features = listOf(FEATURE_CLEAR_FIELD))
    private var agentInfo = typingInfo

    @Test
    fun `prints the character count and the target`() {
        writePortFile(home, notes)

        val result = run(listOf("type", "hello world", "--into", "Search")) { typed(search, 11) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("Typed 11 characters into text \"Search\"\n", result.stdout)
    }

    @Test
    fun `prints only the character count without a target`() {
        writePortFile(home, notes)

        val result = run(listOf("type", "a")) { typed(node = null, characterCount = 1) }

        assertEquals("Typed 1 character\n", result.stdout)
    }

    @Test
    fun `prints the protocol result when json is asked`() {
        writePortFile(home, notes)
        val typed = CommandResult.Typed(search, characterCount = 5)

        val result = run(listOf("type", "hello", "--json")) { answered(typed) }

        assertEquals(CommandResultCodec.encode(typed) + "\n", result.stdout)
    }

    @Test
    fun `sends the text with a contains target, window and clear`() {
        writePortFile(home, notes)

        run(listOf("type", "hi", "--into", "Sea", "--contains", "--index", "1", "-w", "Main", "--clear")) {
            typed(search, 2)
        }

        val target = TapTarget.ByText("Sea", TextMatch.CONTAINS, index = 1)
        assertEquals(
            listOf(
                Command.Type(
                    "hi",
                    target,
                    WindowSelector.ByTitle("Main"),
                    clear = true,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            sentTypes,
        )
    }

    @Test
    fun `sends a tag target`() {
        writePortFile(home, notes)

        run(listOf("type", "hi", "--into-tag", "search")) { typed(search, 2) }

        assertEquals(
            listOf(
                Command.Type(
                    "hi",
                    TapTarget.ByTag("search", index = null),
                    window = null,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            sentTypes,
        )
    }

    @Test
    fun `sends the default wait when typing into an element`() {
        writePortFile(home, notes)

        run(listOf("type", "hi", "--into-tag", "search")) { typed(search, 2) }

        assertEquals(listOf(DEFAULT_TARGET_WAIT_MS), sentTypes.map { type -> type.targetWaitMs })
    }

    @Test
    fun `types into the focused element with --wait 0`() {
        writePortFile(home, notes)

        val result = run(listOf("type", "hi", "--wait", "0")) { typed(node = null, characterCount = 2) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(listOf(Command.Type("hi", target = null, window = null)), sentTypes)
    }

    @Test
    fun `refuses --wait without a target for type`() {
        writePortFile(home, notes)

        val result = run(listOf("type", "hi", "--wait", "3s")) { typed(node = null, characterCount = 2) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(
            result.stderr.contains("--wait needs a target: add --into, --into-tag or --into-mark"),
            result.stderr,
        )
        assertEquals(emptyList<Command.Type>(), sentTypes)
    }

    @Test
    fun `sends no target when none is given`() {
        writePortFile(home, notes)

        run(listOf("type", "hi")) { typed(node = null, characterCount = 2) }

        assertEquals(listOf(Command.Type("hi", target = null, window = null)), sentTypes)
    }

    @Test
    fun `sends a text that starts with a dash after a double dash`() {
        writePortFile(home, notes)

        run(listOf("type", "--", "-x")) { typed(node = null, characterCount = 2) }

        assertEquals(listOf(Command.Type("-x", target = null, window = null)), sentTypes)
    }

    @Test
    fun `sends a text that starts with an at sign`() {
        writePortFile(home, notes)

        run(listOf("type", "@team")) { typed(node = null, characterCount = 5) }

        assertEquals(listOf(Command.Type("@team", target = null, window = null)), sentTypes)
    }

    @Test
    fun `exits two for empty text`() {
        val result = run(listOf("type", "")) { typed(node = null, characterCount = 0) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(InputText.EMPTY_TEXT), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Type>(), sentTypes)
    }

    @Test
    fun `clears a field when the text is empty and clear is given`() {
        writePortFile(home, notes)
        agentInfo = clearingInfo

        val result = run(listOf("type", "", "--clear", "--into", "Search")) { typed(search, 0) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        val target = TapTarget.ByText("Search", TextMatch.EXACT, index = null)
        assertEquals(
            listOf(Command.Type("", target, window = null, clear = true, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            sentTypes,
        )
    }

    @Test
    fun `refuses an empty text without clear with the hint`() {
        val result = run(listOf("type", "", "--into", "Search")) { typed(search, 0) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        val expected = "The text to type is empty. To only clear a field, add --clear."
        assertTrue(result.stderr.contains(expected), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Type>(), sentTypes)
    }

    @Test
    fun `says it cleared the field`() {
        writePortFile(home, notes)
        agentInfo = clearingInfo

        val result = run(listOf("type", "", "--clear", "--into", "Search")) { typed(search, 0) }

        assertEquals("Cleared text \"Search\"\n", result.stdout)
    }

    @Test
    fun `says it cleared the focused element`() {
        writePortFile(home, notes)
        agentInfo = clearingInfo

        val result = run(listOf("type", "", "--clear")) { typed(node = null, characterCount = 0) }

        assertEquals("Cleared the focused element\n", result.stdout)
    }

    @Test
    fun `says the agent is too old to clear without typing`() {
        writePortFile(home, notes)

        val result = run(listOf("type", "", "--clear")) { typed(node = null, characterCount = 0) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected =
            "The agent in Notes (pid 101) is older and doesn't support --clear with an empty text; " +
                "relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command.Type>(), sentTypes)
    }

    @Test
    fun `shows the text as required in the usage`() {
        val result = run(listOf("type", "--help")) { typed(search, 0) }

        assertTrue(result.stdout.startsWith("Usage: cdb type [<options>] <text>\n"), "Stdout: ${result.stdout}")
    }

    @Test
    fun `types into the element chosen by role and regex`() {
        writePortFile(home, notes)
        agentInfo = typingInfo.copy(features = SELECTOR_FEATURES)

        run(listOf("type", "hi", "--into", "^Sea", "--regex", "--role", "text")) { typed(search, 2) }

        val target = TapTarget.ByText("^Sea", TextMatch.REGEX, index = null, role = "text")
        assertEquals(
            listOf(Command.Type("hi", target, window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            sentTypes,
        )
    }

    @Test
    fun `exits two when no text is given`() {
        val result = run(listOf("type", "--into", "Search")) { typed(search, 0) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("missing argument <text>"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when both into and into-tag are given`() {
        val result = run(listOf("type", "hi", "--into", "Search", "--into-tag", "search")) { typed(search, 2) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("at most one of --into and --into-tag"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when contains is given without into`() {
        val result = run(listOf("type", "hi", "--into-tag", "search", "--contains")) { typed(search, 2) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("--contains matches the text of --into"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when an index is given without a target`() {
        val result = run(listOf("type", "hi", "--index", "0")) { typed(search, 2) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("--index picks among elements"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `never prints the typed text`() {
        writePortFile(home, notes)

        val result = run(listOf("type", SECRET, "--into", "Password")) { typed(search, SECRET.length) }

        assertTextNeverShown(result)
    }

    @Test
    fun `keeps the typed text out of a refusal`() {
        writePortFile(home, notes)

        val result = run(listOf("type", SECRET)) { failed(AgentError.BadRequest("No element has keyboard focus")) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTextNeverShown(result)
    }

    @Test
    fun `keeps the typed text out of a flag combination error`() {
        val result = run(listOf("type", SECRET, "--into", "Password", "--into-tag", "password")) { typed(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTextNeverShown(result)
    }

    @Test
    fun `keeps the typed text out of an extra argument error`() {
        val result = run(listOf("type", "hunter2", "secret")) { typed(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(InputText.EXTRA_ARGUMENT), "Stderr: ${result.stderr}")
        assertFalse(result.output.contains("secret"), "Output: ${result.output}")
    }

    @Test
    fun `keeps a text that looks like an option out of the error`() {
        val result = run(listOf("type", "-$SECRET")) { typed(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(InputText.UNKNOWN_OPTION), "Stderr: ${result.stderr}")
        assertFalse(result.output.contains("-z"), "Output: ${result.output}")
    }

    @Test
    fun `keeps a text that looks like a long option out of the error`() {
        val result = run(listOf("type", "--$SECRET")) { typed(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTextNeverShown(result)
    }

    @Test
    fun `keeps the typed text out of several usage errors at once`() {
        val result = run(listOf("type", "--$SECRET", "more", "words")) { typed(search, 1) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTextNeverShown(result)
        assertFalse(result.output.contains("words"), "Output: ${result.output}")
    }

    @Test
    fun `exits two for a text that starts with -h`() {
        writePortFile(home, notes)

        val result = run(listOf("type", "-hh")) { typed(node = null, characterCount = 3) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(InputText.UNKNOWN_OPTION), "Stderr: ${result.stderr}")
    }

    @Test
    fun `suggests cdb's own option names for an unknown option`() {
        val result = run(listOf("type", "hi", "--intoo", "Search")) { typed(search, 2) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("Did you mean one of --into, "), "Stderr: ${result.stderr}")
    }

    @Test
    fun `says the agent is too old for type`() {
        writePortFile(home, notes)
        agentInfo = CommandResult.InfoResult("0.2.0", windowCount = 1, SLICE_ONE_COMMANDS + COMMAND_WAIT)

        val result = run(listOf("type", "hi")) { typed(node = null, characterCount = 2) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected =
            "The agent in Notes (pid 101) is older and doesn't support type; relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command.Type>(), sentTypes)
    }

    @Test
    fun `types into a numbered element`() {
        writePortFile(home, notes)
        marks.save(notes, MarkSet(0, listOf(Mark(1, searchElement))))
        agentInfo = typingInfo.copy(features = listOf(FEATURE_SELECTOR_MARK))

        run(listOf("type", "hello", "--into-mark", "1")) { typed(search, characterCount = 5) }

        assertEquals(
            listOf(
                Command.Type("hello", TapTarget.ByMark(1, searchElement), null, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            sentTypes,
        )
    }

    @Test
    fun `refuses an into mark with an into text`() {
        writePortFile(home, notes)

        val result =
            run(listOf("type", "hello", "--into", "Search", "--into-mark", "1")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("Give at most one of --into, --into-tag and --into-mark."), result.stderr)
        assertEquals(emptyList<Command.Type>(), sentTypes)
    }

    @Test
    fun `reports a numbered element that changed`() {
        writePortFile(home, notes)
        marks.save(notes, MarkSet(0, listOf(Mark(1, searchElement))))
        agentInfo = typingInfo.copy(features = listOf(FEATURE_SELECTOR_MARK))

        val result = run(listOf("type", "hello", "--into-mark", "1")) { failed(AgentError.NotFound(emptyList())) }

        val expected =
            "Element 1 (text \"Search\") is no longer where the numbered screenshot showed it in Notes (pid 101): " +
                "the screen changed. Nothing is there now. Take a new numbered screenshot: cdb screenshot --marks\n"
        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(expected, result.stderr)
    }

    private fun assertTextNeverShown(result: CliktCommandTestResult) {
        assertFalse(result.output.contains(SECRET), "Output: ${result.output}")
    }

    private fun run(
        arguments: List<String>,
        answerType: () -> ClientResult,
    ) = CdbCommand()
        .subcommands(TypeCommand(fakeRunner(answerType), NO_PROGRESS))
        .let { command ->
            command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        }

    private fun fakeRunner(answerType: () -> ClientResult) =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks)) { _, command, _ ->
            when (command) {
                is Command.Type -> {
                    sentTypes.add(command)
                    answerType()
                }

                else -> {
                    answered(agentInfo)
                }
            }
        }

    private fun typed(
        node: UiNode?,
        characterCount: Int,
    ) = answered(CommandResult.Typed(node, characterCount))

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))

    private fun failed(error: AgentError) = ClientResult.Answered(Response.Outcome.Failure(error))
}
