package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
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
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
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

class KeyCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val search = sampleNode(name = "Search").copy(role = "text")
    private val typingCommands = SLICE_ONE_COMMANDS + COMMAND_WAIT + COMMAND_TYPE + COMMAND_KEY
    private val typingInfo = CommandResult.InfoResult("0.3.0", windowCount = 1, typingCommands)
    private val sentKeys = mutableListOf<Command.Key>()
    private val marks = MemoryMarkStore()
    private var agentInfo = typingInfo

    @Test
    fun `prints the pressed keys`() {
        writePortFile(home, notes)

        val result = run(listOf("key", "enter")) { pressed(node = null) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("Pressed enter\n", result.stdout)
    }

    @Test
    fun `presses on the element chosen by role`() {
        writePortFile(home, notes)
        agentInfo = typingInfo.copy(features = SELECTOR_FEATURES)

        run(listOf("key", "enter", "--on", "Search", "--role", "text")) { pressed(search) }

        val target = TapTarget.ByText("Search", TextMatch.EXACT, index = null, role = "text")
        assertEquals(
            listOf(
                Command.Key(
                    listOf(KeyPress(KeyName.ENTER)),
                    target,
                    window = null,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            sentKeys,
        )
    }

    @Test
    fun `prints the pressed keys and the target`() {
        writePortFile(home, notes)

        val result = run(listOf("key", "cmd+a", "backspace", "--on", "Search")) { pressed(search) }

        assertEquals("Pressed cmd+a backspace on text \"Search\"\n", result.stdout)
    }

    @Test
    fun `says which menu item a key press chose`() {
        writePortFile(home, notes)
        val chose = CommandResult.Pressed(node = null, menuItems = listOf(listOf("View", "Work")))

        val result = run(listOf("key", "meta+3")) { answered(chose) }

        assertEquals("Pressed meta+3 (chose View > Work)\n", result.stdout)
    }

    @Test
    fun `says every menu item the key presses chose`() {
        writePortFile(home, notes)
        val chose = CommandResult.Pressed(null, listOf(listOf("View", "Work"), listOf("Help", "About")))

        val result = run(listOf("key", "meta+3", "meta+h")) { answered(chose) }

        assertEquals("Pressed meta+3 meta+h (chose View > Work) (chose Help > About)\n", result.stdout)
    }

    @Test
    fun `prints the protocol result when json is asked`() {
        writePortFile(home, notes)
        val pressed = CommandResult.Pressed(search)

        val result = run(listOf("key", "tab", "--json")) { answered(pressed) }

        assertEquals(CommandResultCodec.encode(pressed) + "\n", result.stdout)
    }

    @Test
    fun `carries the chosen menu items in json when a key chose one`() {
        writePortFile(home, notes)
        val chose = CommandResult.Pressed(node = null, menuItems = listOf(listOf("View", "Work")))

        val result = run(listOf("key", "meta+3", "--json")) { answered(chose) }

        assertTrue(result.stdout.contains("\"menuItems\":[[\"View\",\"Work\"]]"), result.stdout)
    }

    @Test
    fun `leaves menu items out of json when no key chose one`() {
        writePortFile(home, notes)

        val result = run(listOf("key", "tab", "--json")) { answered(CommandResult.Pressed(search)) }

        assertFalse(result.stdout.contains("menuItems"), result.stdout)
    }

    @Test
    fun `sends the keys in order with a contains target and window`() {
        writePortFile(home, notes)

        run(listOf("key", "ctrl+shift+K", "Tab", "--on", "Sea", "--contains", "--index", "1", "-w", "0")) {
            pressed(search)
        }

        val keys = listOf(KeyPress(KeyName.K, setOf(KeyModifier.CTRL, KeyModifier.SHIFT)), KeyPress(KeyName.TAB))
        val target = TapTarget.ByText("Sea", TextMatch.CONTAINS, index = 1)
        assertEquals(
            listOf(Command.Key(keys, target, WindowSelector.ByIndex(0), targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            sentKeys,
        )
    }

    @Test
    fun `sends a tag target`() {
        writePortFile(home, notes)

        run(listOf("key", "enter", "--on-tag", "search")) { pressed(search) }

        val expected =
            Command.Key(
                listOf(KeyPress(KeyName.ENTER)),
                TapTarget.ByTag("search", index = null),
                null,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf(expected), sentKeys)
    }

    @Test
    fun `sends the wait that is given with keys on an element`() {
        writePortFile(home, notes)

        run(listOf("key", "Enter", "--on", "Search", "--wait", "3s")) { pressed(search) }

        assertEquals(listOf(3_000L), sentKeys.map { key -> key.targetWaitMs })
    }

    @Test
    fun `presses keys on the focused element with --wait 0`() {
        writePortFile(home, notes)

        val result = run(listOf("key", "Enter", "--wait", "0")) { pressed(search) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(listOf(0L), sentKeys.map { key -> key.targetWaitMs })
    }

    @Test
    fun `refuses --wait without a target for key`() {
        writePortFile(home, notes)

        val result = run(listOf("key", "Enter", "--wait", "3s")) { pressed(search) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("--wait needs a target: add --on, --on-tag or --on-mark"), result.stderr)
    }

    @Test
    fun `exits two for an unknown key listing the valid names`() {
        val result = run(listOf("key", "entr")) { pressed(node = null) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("\"entr\" is not a key."), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("enter, tab, escape"), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command.Key>(), sentKeys)
    }

    @Test
    fun `exits two for a spec with a trailing plus`() {
        val result = run(listOf("key", "cmd+")) { pressed(node = null) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(emptyList<Command.Key>(), sentKeys)
    }

    @Test
    fun `exits two when no key is given`() {
        val result = run(listOf("key")) { pressed(node = null) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
    }

    @Test
    fun `exits two when both on and on-tag are given`() {
        val result = run(listOf("key", "enter", "--on", "Search", "--on-tag", "search")) { pressed(search) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("at most one of --on and --on-tag"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `says the agent is too old for key`() {
        writePortFile(home, notes)
        agentInfo = CommandResult.InfoResult("0.2.0", windowCount = 1, SLICE_ONE_COMMANDS + COMMAND_WAIT)

        val result = run(listOf("key", "enter")) { pressed(node = null) }

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        val expected =
            "The agent in Notes (pid 101) is older and doesn't support key; relaunch it with cdb launch\n"
        assertEquals(expected, result.stderr)
        assertEquals(emptyList<Command.Key>(), sentKeys)
    }

    @Test
    fun `presses keys on a numbered element`() {
        writePortFile(home, notes)
        val searchElement = MarkedElement("text", "Search", null, 0, search.bounds)
        marks.save(notes, MarkSet(0, listOf(Mark(1, searchElement))))
        agentInfo = typingInfo.copy(features = listOf(FEATURE_SELECTOR_MARK))

        run(listOf("key", "Enter", "--on-mark", "1")) { pressed(search) }

        assertEquals(listOf(TapTarget.ByMark(1, searchElement)), sentKeys.map { key -> key.target })
    }

    private fun run(
        arguments: List<String>,
        answerKey: () -> ClientResult,
    ) = CdbCommand()
        .subcommands(KeyCommand(fakeRunner(answerKey), NO_PROGRESS))
        .let { command ->
            command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        }

    private fun fakeRunner(answerKey: () -> ClientResult) =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks)) { _, command, _ ->
            when (command) {
                is Command.Key -> {
                    sentKeys.add(command)
                    answerKey()
                }

                else -> {
                    answered(agentInfo)
                }
            }
        }

    private fun pressed(node: UiNode?) = answered(CommandResult.Pressed(node))

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
