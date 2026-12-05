package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.marks.Mark
import com.mitsinsar.cdb.cli.marks.MarkSet
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val rowsList =
    UiNode("list", null, null, emptySet(), null, Bounds(0.0, 0.0, 200.0, 300.0), "rows", 0, emptyList())
private val laterRow =
    UiNode("text", "Row 40", null, emptySet(), null, Bounds(0.0, 100.0, 200.0, 20.0), null, 0, emptyList())

class ScrollCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { GestureCommandHarness(home, { runner -> ScrollCommand(runner, NO_PROGRESS) }) }
    private val selectorHarness by lazy {
        GestureCommandHarness(
            home,
            { runner -> ScrollCommand(runner, NO_PROGRESS) },
            GESTURE_INFO.copy(features = SELECTOR_FEATURES),
        )
    }

    @Test
    fun `scrolls inside the named container and prints it with the steps`() {
        val run =
            harness.run(listOf("scroll", "up", "--in-tag", "rows", "--steps", "5")) {
                answered(CommandResult.Scrolled(rowsList, steps = 5))
            }

        val rows = TapTarget.ByTag("rows", index = null)
        assertEquals(
            listOf(
                Command.Scroll(
                    rows,
                    window = null,
                    ScrollDirection.UP,
                    steps = 5,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            run.sent,
        )
        assertEquals("Scrolled up 5 steps in list \"rows\"\n", run.result.stdout)
    }

    @Test
    fun `sends the default wait with scroll --in`() {
        val run =
            harness.run(
                listOf("scroll", "--in-tag", "rows"),
            ) { answered(CommandResult.Scrolled(rowsList, steps = 3)) }

        assertEquals(
            listOf(DEFAULT_TARGET_WAIT_MS),
            run.sent.map { command -> (command as Command.Scroll).targetWaitMs },
        )
    }

    @Test
    fun `refuses --wait without --in`() {
        val run = harness.run(listOf("scroll", "--wait", "3s")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(
            run.result.stderr.contains(
                "--wait needs a target: add --in, --in-tag, --in-mark, --to, --to-tag or --to-mark",
            ),
            run.result.stderr,
        )
    }

    @Test
    fun `scrolls the window with --wait 0`() {
        val run = harness.run(listOf("scroll", "--wait", "0")) { answered(CommandResult.Scrolled(null, steps = 3)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertEquals(listOf(0L), run.sent.map { command -> (command as Command.Scroll).targetWaitMs })
    }

    @Test
    fun `scrolls until the element shows with --wait 0`() {
        val arguments = listOf("scroll", "--in-tag", "rows", "--until", "Row 40", "--wait", "0")

        val run = harness.run(arguments) { answered(CommandResult.ScrolledTo(laterRow, steps = 2)) }

        assertEquals(ExitCode.DONE.value, run.result.statusCode)
    }

    @Test
    fun `refuses --wait with scroll --until`() {
        val arguments = listOf("scroll", "--in-tag", "rows", "--until", "Row 40", "--wait", "3s")

        val run = harness.run(arguments) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--wait does not go with --until"), run.result.stderr)
    }

    @Test
    fun `sends the role and regex flags with the until text`() {
        val arguments = listOf("scroll", "--until", "^Row 4", "--regex", "--role", "text")

        val run = selectorHarness.run(arguments) { answered(CommandResult.ScrolledTo(laterRow, steps = 12)) }

        val target = TapTarget.ByText("^Row 4", TextMatch.REGEX, index = null, role = "text")
        val expected =
            Command.ScrollUntil(
                target,
                null,
                null,
                ScrollDirection.DOWN,
                SCROLL_UNTIL_DEFAULT_MAX_STEPS,
                SCROLL_UNTIL_DEFAULT_TIMEOUT_MS,
            )
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `exits two naming until when regex is given without it`() {
        val run =
            harness.run(
                listOf("scroll", "--regex"),
            ) { answered(CommandResult.Scrolled(container = null, steps = 3)) }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "--regex reads the text of --until as a pattern, so it needs --until."
        assertTrue(run.result.stderr.contains(expected), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `scrolls inside the container chosen by in-role`() {
        val run =
            selectorHarness.run(listOf("scroll", "--in-role", "list")) {
                answered(CommandResult.Scrolled(rowsList, steps = 3))
            }

        val container = TapTarget.ByRole("list", index = null)
        assertEquals(
            listOf<Command>(
                Command.Scroll(
                    container,
                    window = null,
                    ScrollDirection.DOWN,
                    steps = 3,
                    targetWaitMs = DEFAULT_TARGET_WAIT_MS,
                ),
            ),
            run.sent,
        )
    }

    @Test
    fun `prints the steps alone when the window scrolled`() {
        val run = harness.run(listOf("scroll")) { answered(CommandResult.Scrolled(container = null, steps = 3)) }

        assertEquals("Scrolled down 3 steps\n", run.result.stdout)
    }

    @Test
    fun `scrolls until the element shows and prints it`() {
        val run =
            harness.run(listOf("scroll", "--until", "Row 40", "--in-tag", "rows", "--timeout", "4s")) {
                answered(CommandResult.ScrolledTo(laterRow, steps = 12))
            }

        val target = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)
        val rows = TapTarget.ByTag("rows", index = null)
        val expected =
            Command.ScrollUntil(
                target,
                rows,
                null,
                ScrollDirection.DOWN,
                SCROLL_UNTIL_DEFAULT_MAX_STEPS,
                4_000L,
            )
        assertEquals(listOf(expected), run.sent)
        assertEquals("Scrolled to text \"Row 40\" in 12 steps\n", run.result.stdout)
    }

    @Test
    fun `exits one with the closest matches at the end of the list`() {
        val endOfScroll = AgentError.NotFound(listOf("Row 19"), MissingSubject.ELEMENT, NotFoundReason.END_OF_SCROLL, 9)

        val run = harness.run(listOf("scroll", "--until", "Row 99")) { failed(endOfScroll) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "Scrolled to the end of the window in 9 steps without finding text \"Row 99\" in Notes (pid 101). " +
                "Closest: \"Row 19\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `exits one with the closest matches when the steps run out`() {
        val ranOut = AgentError.Timeout("Scrolled 50 steps without finding text \"Row 99\"", listOf("Row 19"))

        val run = harness.run(listOf("scroll", "--until", "Row 99")) { failed(ranOut) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "Stopped scrolling the window in Notes (pid 101): Scrolled 50 steps without finding text \"Row 99\". " +
                "Closest: \"Row 19\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `picks the container among several matches with in-index`() {
        val run =
            harness.run(listOf("scroll", "--until", "Row 40", "--in-tag", "rows", "--in-index", "1")) {
                answered(CommandResult.ScrolledTo(laterRow, steps = 2))
            }

        val container = (run.sent.single() as Command.ScrollUntil).container
        assertEquals(TapTarget.ByTag("rows", index = 1), container)
    }

    @Test
    fun `exits two when an index is given`() {
        val run = harness.run(listOf("scroll", "--until", "Row", "--index", "1")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("no such option --index"), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `names in-index when several containers match`() {
        val ambiguous = AgentError.Ambiguous(listOf(rowsList, rowsList))

        val run = harness.run(listOf("scroll", "--in-tag", "rows")) { failed(ambiguous) }

        val header =
            run.result.stderr
                .lines()
                .first()
        assertEquals("2 elements match in Notes (pid 101); use --in-index to pick one:", header)
    }

    @Test
    fun `scrolls inside a numbered element`() {
        val rowsElement = MarkedElement("list", null, "rows", 0, rowsList.bounds)
        val markHarness =
            GestureCommandHarness(home, { runner -> ScrollCommand(runner, NO_PROGRESS) }, MARK_INFO).also { harness ->
                harness.rememberMarks(MarkSet(0, listOf(Mark(1, rowsElement))))
            }

        val scrolled = answered(CommandResult.Scrolled(rowsList, steps = 3))

        val run = markHarness.run(listOf("scroll", "--in-mark", "1")) { scrolled }

        val expected =
            Command.Scroll(
                TapTarget.ByMark(1, rowsElement),
                null,
                ScrollDirection.DOWN,
                3,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `scrolls at a point`() {
        val run =
            harness.run(
                listOf("scroll", "up", "--at", "40,60"),
            ) { answered(CommandResult.Scrolled(null, steps = 3)) }

        val expected =
            Command.Scroll(
                TapTarget.At(40.0, 60.0),
                window = null,
                ScrollDirection.UP,
                steps = 3,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `refuses --at with --in`() {
        val run = harness.run(listOf("scroll", "--at", "40,60", "--in", "Rows")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(
            run.result.stderr.contains("--at scrolls what is under a point, so it does not go with --in"),
            run.result.stderr,
        )
    }

    @Test
    fun `refuses --at with --to`() {
        val run = harness.run(listOf("scroll", "--at", "40,60", "--to", "Save")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(
            run.result.stderr.contains("--at scrolls what is under a point, so it does not go with --to"),
            run.result.stderr,
        )
    }

    @Test
    fun `refuses --at with --until`() {
        val run = harness.run(listOf("scroll", "--at", "40,60", "--until", "Row 40")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(
            run.result.stderr.contains("--at scrolls what is under a point, so it does not go with --until"),
            run.result.stderr,
        )
    }
}
