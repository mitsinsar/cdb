package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.DragText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.DRAG_MAX_DURATION_MS
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class DragCommandTest {
    @TempDir
    lateinit var home: Path

    private val card = sampleNode(name = "Card")
    private val harness by lazy { GestureCommandHarness(home, { runner -> DragCommand(runner, NO_PROGRESS) }) }

    @Test
    fun `drags from an element to a point with the defaults and prints both ends`() {
        val run =
            harness.run(listOf("drag", "Card", "--to-at", "480,300")) {
                answered(CommandResult.Dragged(card, to = null))
            }

        val from = TapTarget.ByText("Card", TextMatch.EXACT, index = null)
        val expected =
            Command.Drag(
                from,
                TapTarget.At(480.0, 300.0),
                null,
                DRAG_DEFAULT_STEPS,
                DRAG_DEFAULT_DURATION_MS,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf(expected), run.sent)
        assertEquals("Dragged push button \"Card\" at 60.25,40 to 480,300\n", run.result.stdout)
    }

    @Test
    fun `drags to the element chosen by to-role`() {
        val harness =
            GestureCommandHarness(
                home,
                { runner -> DragCommand(runner, NO_PROGRESS) },
                GESTURE_INFO.copy(features = SELECTOR_FEATURES),
            )

        val run =
            harness.run(
                listOf("drag", "Card", "--to-role", "list"),
            ) { answered(CommandResult.Dragged(card, to = null)) }

        val from = TapTarget.ByText("Card", TextMatch.EXACT, index = null)
        val to = TapTarget.ByRole("list", index = null)
        val expected =
            Command.Drag(
                from,
                to,
                null,
                DRAG_DEFAULT_STEPS,
                DRAG_DEFAULT_DURATION_MS,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `sends the wait that is given with a drag`() {
        val run =
            harness.run(listOf("drag", "Card", "--to-at", "480,300", "--wait", "0")) {
                answered(CommandResult.Dragged(card, to = null))
            }

        assertEquals(listOf(0L), run.sent.map { command -> (command as Command.Drag).targetWaitMs })
    }

    @Test
    fun `sends the steps and duration that are given`() {
        val arguments = listOf("drag", "--at", "120,300", "--to-tag", "done", "--steps", "20", "--duration", "500ms")

        val run = harness.run(arguments) { answered(CommandResult.Dragged(from = null, to = card)) }

        val to = TapTarget.ByTag("done", index = null)
        assertEquals(
            listOf(Command.Drag(TapTarget.At(120.0, 300.0), to, null, 20, 500L, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            run.sent,
        )
    }

    @Test
    fun `drags from one numbered element to another`() {
        val markHarness =
            GestureCommandHarness(home, { runner -> DragCommand(runner, NO_PROGRESS) }, MARK_INFO).also {
                it.rememberMarks(TWELVE_MARKS)
            }

        val run =
            markHarness.run(listOf("drag", "--mark", "3", "--to-mark", "12")) {
                answered(CommandResult.Dragged(card, card))
            }

        val from = TapTarget.ByMark(3, TWELVE_MARKS.marks[2].element)
        val expected =
            Command.Drag(
                from,
                TapTarget.ByMark(12, SAVE_ELEMENT),
                null,
                DRAG_DEFAULT_STEPS,
                DRAG_DEFAULT_DURATION_MS,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `refuses a to mark with a to text`() {
        val run = harness.run(listOf("drag", "Card", "--to", "Bin", "--to-mark", "12")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "Give at most one of --to, --to-tag and --to-mark."
        assertTrue(run.result.stderr.contains(expected), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `exits two when no end is given`() {
        val run = harness.run(listOf("drag", "Card")) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(
            run.result.stderr.contains(TapTargetText.needsOneTarget(DRAG_END_FLAGS)),
            "Stderr: ${run.result.stderr}",
        )
    }

    @Test
    fun `exits two when the duration is longer than the longest drag`() {
        val run =
            harness.run(
                listOf("drag", "Card", "--to", "Done", "--duration", "31s"),
            ) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val message = DragText.durationTooLong(DRAG_MAX_DURATION_MS)
        assertTrue(run.result.stderr.contains(message), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `says a numbered end moved and how to retake when both ends are numbered`() {
        val markHarness =
            GestureCommandHarness(home, { runner -> DragCommand(runner, NO_PROGRESS) }, MARK_INFO).also {
                it.rememberMarks(TWELVE_MARKS)
            }
        val miss = AgentError.NotFound(listOf("Saved"), MissingSubject.ELEMENT)

        val run = markHarness.run(listOf("drag", "--mark", "3", "--to-mark", "12")) { failed(miss) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "An end of the drag is no longer where the numbered screenshot showed it in Notes (pid 101): " +
                "the screen changed. From element 3 (push button \"Row 3\"), to element 12 (push button \"Save\"). " +
                "Now there: \"Saved\". Take a new numbered screenshot: cdb screenshot --marks\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `adds how to retake when one end of a missed drag is numbered`() {
        val markHarness =
            GestureCommandHarness(home, { runner -> DragCommand(runner, NO_PROGRESS) }, MARK_INFO).also {
                it.rememberMarks(TWELVE_MARKS)
            }
        val miss = AgentError.NotFound(listOf("Bin"), MissingSubject.ELEMENT)

        val run = markHarness.run(listOf("drag", "--mark", "12", "--to", "Bim")) { failed(miss) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "An end of the drag matches no element in Notes (pid 101): " +
                "from element 12 (push button \"Save\"), to text \"Bim\". Closest: \"Bin\". " +
                "If the screen changed, take a new numbered screenshot: cdb screenshot --marks\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `names both ends when the agent finds no element for an end`() {
        val miss = AgentError.NotFound(listOf("Drop zone"), MissingSubject.ELEMENT)

        val run = harness.run(listOf("drag", "Card", "--to", "Dropzone")) { failed(miss) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val expected =
            "An end of the drag matches no element in Notes (pid 101) after waiting 2s: " +
                "from text \"Card\", to text \"Dropzone\". Closest: \"Drop zone\"\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `names both index flags when several elements match an end`() {
        val ambiguous = AgentError.Ambiguous(listOf(card, card))

        val run = harness.run(listOf("drag", "Card", "--to", "Done")) { failed(ambiguous) }

        val header =
            run.result.stderr
                .lines()
                .first()
        assertEquals("2 elements match in Notes (pid 101); use --index or --to-index to pick one:", header)
    }

    @Test
    fun `sends via points in order`() {
        val viaInfo = GESTURE_INFO.copy(features = listOf(FEATURE_DRAG_VIA))
        val viaHarness = GestureCommandHarness(home, { runner -> DragCommand(runner, NO_PROGRESS) }, viaInfo)
        val arguments = listOf("drag", "Card", "--via", "10,20", "--via", "30.5,40", "--to-at", "50,60")

        val run = viaHarness.run(arguments) { answered(CommandResult.Dragged(card, to = null)) }

        val drag = run.sent.single() as Command.Drag
        assertEquals(listOf(Point(10.0, 20.0), Point(30.5, 40.0)), drag.via)
    }

    @Test
    fun `exits two with too few steps`() {
        val arguments = listOf("drag", "Card", "--via", "10,20", "--to-at", "50,60", "--steps", "1")

        val run = harness.run(arguments) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "--steps 1 is fewer than the 2 segments of the path; give at least 2."
        assertTrue(run.result.stderr.contains(expected), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits two with more than twenty via points`() {
        val via = (1..21).flatMap { index -> listOf("--via", "$index,1") }

        val run = harness.run(listOf("drag", "Card", "--to-at", "50,60") + via) { error("No request expected") }

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "--via gives 21 points; a path takes at most 20."
        assertTrue(run.result.stderr.contains(expected), "Stderr: ${run.result.stderr}")
    }

    @Test
    fun `exits three when the agent cannot drag through points`() {
        val arguments = listOf("drag", "Card", "--via", "10,20", "--to-at", "50,60")

        val run = harness.run(arguments) { error("No request expected") }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--via"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }
}
