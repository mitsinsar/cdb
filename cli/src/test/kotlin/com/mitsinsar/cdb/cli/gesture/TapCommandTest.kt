package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class TapCommandTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val settings = sampleNode(name = "Settings")
    private val selectorInfo = GESTURE_INFO.copy(features = SELECTOR_FEATURES)
    private val olderAgentInfo = GESTURE_INFO.copy(features = emptyList())
    private val settingsTarget = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)

    @Test
    fun `sends a text that starts with an at sign`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("tap", "@team")) { command -> answered(CommandResult.Tapped(settings)).also { sent.add(command) } }

        val target = TapTarget.ByText("@team", TextMatch.EXACT, index = null)
        assertEquals(listOf(Command.Tap(target, window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)), sent)
    }

    @Test
    fun `sends the role and regex flags with the text`() {
        val harness =
            GestureCommandHarness(
                home,
                { runner -> PointerGestureCommand(runner, TAP_KIND, NO_PROGRESS) },
                selectorInfo,
            )

        val run =
            harness.run(
                listOf("tap", "^Sa", "--regex", "--role", "button"),
            ) { answered(CommandResult.Tapped(settings)) }

        val target = TapTarget.ByText("^Sa", TextMatch.REGEX, index = null, role = "button")
        assertEquals(
            listOf<Command>(Command.Tap(target, window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            run.sent,
        )
    }

    @Test
    fun `prints the tapped node and exits zero`() {
        writePortFile(home, notes)

        val result = run(listOf("tap", "Settings")) { answered(CommandResult.Tapped(settings)) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("Tapped push button \"Settings\" at 60.25,40\n", result.stdout)
    }

    @Test
    fun `prints the protocol result when json is asked`() {
        writePortFile(home, notes)
        val tapped = CommandResult.Tapped(settings)

        val result = run(listOf("tap", "--json", "Settings")) { answered(tapped) }

        assertEquals(CommandResultCodec.encode(tapped) + "\n", result.stdout)
    }

    @Test
    fun `sends a contains match with its index and window`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("tap", "Sett", "--contains", "--index", "1", "-w", "Main")) { command ->
            answered(CommandResult.Tapped(settings)).also { sent.add(command) }
        }

        val target = TapTarget.ByText("Sett", TextMatch.CONTAINS, index = 1)
        assertEquals(
            listOf(Command.Tap(target, WindowSelector.ByTitle("Main"), targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            sent,
        )
    }

    @Test
    fun `sends a tag target`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("tap", "--tag", "settings")) { command ->
            answered(CommandResult.Tapped(settings)).also { sent.add(command) }
        }

        assertEquals(
            listOf(
                Command.Tap(
                    TapTarget.ByTag("settings", index = null),
                    window = null,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            sent,
        )
    }

    @Test
    fun `sends window coordinates`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("tap", "--at", "12,30.5")) { command ->
            answered(CommandResult.Tapped(node = null)).also { sent.add(command) }
        }

        assertEquals(
            listOf(Command.Tap(TapTarget.At(12.0, 30.5), window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            sent,
        )
    }

    @Test
    fun `sends the default wait with a tap`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(
            listOf("tap", "Settings"),
        ) { command -> answered(CommandResult.Tapped(settings)).also { sent.add(command) } }

        assertEquals(listOf(Command.Tap(settingsTarget, window = null, DEFAULT_TARGET_WAIT_MS)), sent)
    }

    @Test
    fun `sends no wait with --wait 0`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("tap", "Settings", "--wait", "0")) { command ->
            answered(CommandResult.Tapped(settings)).also { sent.add(command) }
        }

        assertEquals(listOf(Command.Tap(settingsTarget, window = null, targetWaitMs = 0)), sent)
    }

    @Test
    fun `sends the wait that is given`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(listOf("tap", "Settings", "--wait", "5s")) { command ->
            answered(CommandResult.Tapped(settings)).also { sent.add(command) }
        }

        assertEquals(listOf(Command.Tap(settingsTarget, window = null, targetWaitMs = 5_000)), sent)
    }

    @Test
    fun `refuses a wait longer than a minute`() {
        writePortFile(home, notes)

        val result = run(listOf("tap", "Settings", "--wait", "61s")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("--wait must be at most 60s."), result.stderr)
    }

    @Test
    fun `says it waited when the element is still missing`() {
        writePortFile(home, notes)

        val result = run(listOf("tap", "Setings")) { command -> missOrInfo(command, GESTURE_INFO) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(
            "No element \"Setings\" in Notes (pid 101) after waiting 2s. Closest: \"Settings\"\n",
            result.stderr,
        )
    }

    @Test
    fun `notes an agent that cannot wait after a miss`() {
        writePortFile(home, notes)

        val result = run(listOf("tap", "Setings")) { command -> missOrInfo(command, olderAgentInfo) }

        val expected =
            "No element \"Setings\" in Notes (pid 101). Closest: \"Settings\"\n" +
                "Notes (pid 101)'s agent cannot wait for elements; ran without waiting. " +
                "Update cdb in the app to wait.\n"
        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `fetches no agent info when the tap succeeds`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(
            listOf("tap", "Settings"),
        ) { command -> answered(CommandResult.Tapped(settings)).also { sent.add(command) } }

        assertFalse(sent.contains(Command.Info), sent.toString())
    }

    @Test
    fun `fetches no agent info when a tap without a wait misses`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        run(
            listOf("tap", "Setings", "--wait", "0"),
        ) { command -> missOrInfo(command, GESTURE_INFO).also { sent.add(command) } }

        assertFalse(sent.contains(Command.Info), sent.toString())
    }

    @Test
    fun `prints closest matches when nothing matches`() {
        writePortFile(home, notes)
        val elementMiss = AgentError.NotFound(listOf("Settings", "Set up"), MissingSubject.ELEMENT)

        val result = run(listOf("tap", "Setings")) { failed(elementMiss) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(
            "No element \"Setings\" in Notes (pid 101) after waiting 2s. Closest: \"Settings\", \"Set up\"\n",
            result.stderr,
        )
    }

    @Test
    fun `prints the tap refusal for a menu bar item`() {
        writePortFile(home, notes)
        val message = "\"Work\" is in the macOS menu bar; use cdb menu \"View\" \"Work\""

        val result = run(listOf("tap", "Work")) { failed(AgentError.BadRequest(message)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("Notes (pid 101) rejected the request: $message\n", result.stderr)
    }

    @Test
    fun `words a missing tag as a tag`() {
        writePortFile(home, notes)
        val elementMiss = AgentError.NotFound(listOf("settings"), MissingSubject.ELEMENT)

        val result = run(listOf("tap", "--tag", "setings")) { failed(elementMiss) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(
            "No element tagged \"setings\" in Notes (pid 101) after waiting 2s. Closest: \"settings\"\n",
            result.stderr,
        )
    }

    @Test
    fun `lists matches with indexes when ambiguous`() {
        writePortFile(home, notes)
        val lower = settings.copy(bounds = Bounds(x = 10.0, y = 80.0, width = 100.0, height = 40.0))
        val ambiguous = AgentError.Ambiguous(listOf(settings, lower))

        val result = run(listOf("tap", "Settings")) { failed(ambiguous) }

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val expected =
            "2 elements match in Notes (pid 101); use --index to pick one:\n" +
                "  0  push button \"Settings\" at 60.25,40\n" +
                "  1  push button \"Settings\" at 60,100\n"
        assertEquals(expected, result.stderr)
    }

    @Test
    fun `lists the layer of each match when ambiguous`() {
        writePortFile(home, notes)
        val inDialog = settings.copy(layer = NodeLayer(1, LayerKind.DIALOG))
        val lower = settings.copy(bounds = Bounds(x = 10.0, y = 80.0, width = 100.0, height = 40.0))

        val result = run(listOf("tap", "Settings")) { failed(AgentError.Ambiguous(listOf(inDialog, lower))) }

        val expected =
            listOf(
                "  0  push button \"Settings\" at 60.25,40 [dialog layer 1]",
                "  1  push button \"Settings\" at 60,100",
            )
        val matchLines = result.stderr.lines().subList(1, expected.size + 1)
        assertEquals(expected, matchLines)
    }

    @Test
    fun `exits two when both text and at are given`() {
        val result = run(listOf("tap", "Settings", "--at", "1,2")) { answered(CommandResult.Tapped(settings)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("exactly one of"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits four when the agent answers a tap with another kind of result`() {
        writePortFile(home, notes)

        val result = run(listOf("tap", "Settings")) { answered(CommandResult.Hovered(settings)) }

        assertEquals(ExitCode.AGENT_ERROR.value, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.contains("kind of result this command does not expect"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `shows the tap usage when the target is wrong`() {
        val result = run(listOf("tap")) { answered(CommandResult.Tapped(settings)) }

        assertTrue(result.stderr.startsWith("Usage: cdb tap"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when no target is given`() {
        val result = run(listOf("tap")) { answered(CommandResult.Tapped(settings)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
    }

    @Test
    fun `exits two when at is malformed`() {
        val result = run(listOf("tap", "--at", "12")) { answered(CommandResult.Tapped(node = null)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("x,y"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when contains is given without text`() {
        val result = run(listOf("tap", "--tag", "settings", "--contains")) { answered(CommandResult.Tapped(settings)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(
            result.stderr.contains(SelectorText.containsNeedsText(TAP_FLAGS.selector)),
            "Stderr: ${result.stderr}",
        )
    }

    @Test
    fun `exits two when an index is given with at`() {
        val result = run(listOf("tap", "--at", "1,2", "--index", "0")) { answered(CommandResult.Tapped(null)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(TapTargetText.indexNeedsAnElement(TAP_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `taps a numbered element`() {
        val run = markHarness(TAP_KIND).run(listOf("tap", "--mark", "12")) { answered(CommandResult.Tapped(settings)) }

        assertEquals(
            listOf(
                Command.Tap(TapTarget.ByMark(12, SAVE_ELEMENT), window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            run.sent,
        )
        assertEquals(ExitCode.DONE.value, run.result.statusCode)
    }

    @Test
    fun `refuses a mark with a text`() {
        val run = markHarness(TAP_KIND).run(listOf("tap", "Save", "--mark", "12")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("Give exactly one of a text, --tag, --at or --mark."), run.result.stderr)
    }

    @Test
    fun `refuses a mark with index`() {
        val arguments = listOf("tap", "--mark", "12", "--index", "1")

        val run = markHarness(TAP_KIND).run(arguments) { error("No request expected") }

        val expected = "--index picks one of several matches, and --mark already names one element; leave out --index."
        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(expected), run.result.stderr)
    }

    @Test
    fun `refuses a mark of zero`() {
        val run = markHarness(TAP_KIND).run(listOf("tap", "--mark", "0")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses a number the app does not have`() {
        val run = markHarness(TAP_KIND).run(listOf("tap", "--mark", "99")) { error("No request expected") }

        val expected = "There is no element 99 in the last numbered screenshot of Notes (pid 101); it has 1 to 12."
        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains(expected), run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `reports an element that changed`() {
        val saved = failed(AgentError.NotFound(listOf("Saved")))

        val run = markHarness(TAP_KIND).run(listOf("tap", "--mark", "12")) { saved }

        val expected =
            "Element 12 (push button \"Save\") is no longer where the numbered screenshot showed it in " +
                "Notes (pid 101): the screen changed. Now there: \"Saved\". " +
                "Take a new numbered screenshot: cdb screenshot --marks\n"
        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `refuses a mark with a window other than its own`() {
        val run = markHarness(TAP_KIND).run(listOf("tap", "--mark", "12", "-w", "1")) { error("No request expected") }

        val expected =
            "Element 12 (push button \"Save\") is in window 0 of the numbered screenshot, but -w names window 1. " +
                "Leave out -w: the number already names its window.\n"
        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `taps a numbered element in the window it names`() {
        val arguments = listOf("tap", "--mark", "12", "-w", "0")

        val run = markHarness(TAP_KIND).run(arguments) { answered(CommandResult.Tapped(settings)) }

        val expected =
            Command.Tap(
                TapTarget.ByMark(12, SAVE_ELEMENT),
                WindowSelector.ByIndex(0),
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf(expected), run.sent)
    }

    private fun missOrInfo(
        command: Command,
        info: CommandResult.InfoResult,
    ): ClientResult {
        if (command == Command.Info) return answered(info)
        return failed(AgentError.NotFound(listOf("Settings"), MissingSubject.ELEMENT))
    }

    private fun markHarness(kind: PointerGestureKind): GestureCommandHarness =
        GestureCommandHarness(home, { runner -> PointerGestureCommand(runner, kind, NO_PROGRESS) }, MARK_INFO)
            .also { harness -> harness.rememberMarks(TWELVE_MARKS) }

    private fun run(
        arguments: List<String>,
        send: (Command) -> ClientResult,
    ) = CdbCommand()
        .subcommands(PointerGestureCommand(tapRunner(send), TAP_KIND, NO_PROGRESS))
        .let { command ->
            command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        }

    private fun tapRunner(send: (Command) -> ClientResult) =
        CommandRunner(
            RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
        ) { _, command, _ -> send(command) }
}
