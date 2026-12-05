package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val saveButton =
    UiNode("push button", "Save", null, emptySet(), null, Bounds(0.0, 500.0, 80.0, 30.0), null, 0, emptyList())

class ScrollToCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { GestureCommandHarness(home, { runner -> ScrollCommand(runner, NO_PROGRESS) }) }

    @Test
    fun `scrolls to an element and says how far`() {
        val run = harness.run(listOf("scroll", "--to", "Save")) { answered(CommandResult.ScrolledTo(saveButton, 6)) }

        val target = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
        val expected = Command.ScrollTo(target, null, SCROLL_TO_DEFAULT_MAX_STEPS, DEFAULT_TARGET_WAIT_MS)
        assertEquals(listOf<Command>(expected), run.sent)
        assertEquals("Scrolled \"Save\" into view (6 steps)\n", run.result.stdout)
    }

    @Test
    fun `sends the step limit and the wait with --to`() {
        val arguments = listOf("scroll", "--to", "Save", "--max-steps", "9", "--wait", "0")

        val run = harness.run(arguments) { answered(CommandResult.ScrolledTo(saveButton, 2)) }

        val sent = run.sent.single() as Command.ScrollTo
        assertEquals(9, sent.maxSteps)
        assertEquals(0L, sent.targetWaitMs)
    }

    @Test
    fun `says an element was already in view`() {
        val run = harness.run(listOf("scroll", "--to", "Save")) { answered(CommandResult.ScrolledTo(saveButton, 0)) }

        assertEquals("\"Save\" was already in view\n", run.result.stdout)
    }

    @Test
    fun `refuses --to with --until`() {
        val run = harness.run(listOf("scroll", "--to", "Save", "--until", "Row")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--until"), run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses --to with a direction`() {
        val run = harness.run(listOf("scroll", "up", "--to", "Save")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("a direction"), run.result.stderr)
    }

    @Test
    fun `refuses --to with --steps`() {
        val run = harness.run(listOf("scroll", "--to", "Save", "--steps", "3")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--steps"), run.result.stderr)
    }

    @Test
    fun `refuses --to with a container`() {
        val run = harness.run(listOf("scroll", "--to", "Save", "--in-tag", "panel")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("does not go with --in-tag"), run.result.stderr)
    }

    @Test
    fun `refuses --to with a bare --role and names --to-role`() {
        val run = harness.run(listOf("scroll", "--to", "Save", "--role", "button")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--role does not go with --to; use --to-role"), run.result.stderr)
    }

    @Test
    fun `refuses --to with a bare --contains and names --to-contains`() {
        val run = harness.run(listOf("scroll", "--to", "Save", "--contains")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--contains does not go with --to; use --to-contains"), run.result.stderr)
    }

    @Test
    fun `refuses --to with a bare --regex and names --to-regex`() {
        val run = harness.run(listOf("scroll", "--to", "Save", "--regex")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--regex does not go with --to; use --to-regex"), run.result.stderr)
    }

    @Test
    fun `names the --to targets when refusing --wait without a container or --to`() {
        val run = harness.run(listOf("scroll", "--wait", "5s")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(
            run.result.stderr.contains("add --in, --in-tag, --in-mark, --to, --to-tag or --to-mark"),
            run.result.stderr,
        )
    }

    @Test
    fun `hints at scroll --until when --to finds nothing`() {
        val miss = AgentError.NotFound(listOf("Save all"), MissingSubject.ELEMENT)

        val run = harness.run(listOf("scroll", "--to", "Save", "--wait", "0")) { failed(miss) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "No element \"Save\" in Notes (pid 101). Closest: \"Save all\"\n" +
                "If it is in a lazy list, try cdb scroll --until \"Save\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `prints the json result`() {
        val scrolled = CommandResult.ScrolledTo(saveButton, 6)

        val run = harness.run(listOf("scroll", "--to", "Save", "--json")) { answered(scrolled) }

        assertEquals(CommandResultCodec.encode(scrolled) + "\n", run.result.stdout)
    }
}
