package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.gesture.SAVE_ELEMENT
import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.cli.gesture.failed
import com.mitsinsar.cdb.cli.text.summarize
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.mcp.tools.cdb.DragRequest
import com.mitsinsar.cdb.mcp.tools.cdb.PointerGestureRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.cdbToolRegistry
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class DragCallsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { GestureCallsHarness(home) }

    @Test
    fun `sends the role and regex of a drag end`() {
        val request = DragRequest(PointerGestureRequest(tag = "card"), to = "^Done", toRole = "list", toRegex = true)

        harness.toolsAnswering(CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW)).drag(request)

        val to = TapTarget.ByText("^Done", TextMatch.REGEX, index = null, role = "list")
        assertEquals(listOf<TapTarget>(to), harness.sent.map { command -> (command as Command.Drag).to })
    }

    @Test
    fun `refuses a drag end that gives to role without a target`() {
        val request = DragRequest(PointerGestureRequest(tag = "a"), toRegex = true)

        val answer = harness.toolsAnswering(CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW)).drag(request)

        val expected = "\"toRegex\" reads the text of \"to\" as a pattern, so it needs \"to\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `drags with the default steps and duration`() {
        val result = CommandResult.Dragged(from = GESTURE_SETTINGS, to = LATER_ROW)

        val answer =
            harness
                .toolsAnswering(
                    result,
                ).drag(DragRequest(PointerGestureRequest(text = "Settings"), toTag = "done"))

        val from = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)
        val expected =
            Command.Drag(
                from,
                TapTarget.ByTag("done", null),
                null,
                DRAG_DEFAULT_STEPS,
                DRAG_DEFAULT_DURATION_MS,
                targetWaitMs = DEFAULT_TARGET_WAIT_MS,
            )
        assertEquals(listOf<Command>(expected), harness.sent)
        assertEquals(
            ToolAnswer.Succeeded("Dragged ${summarize(GESTURE_SETTINGS)} to ${summarize(LATER_ROW)}", encoded(result)),
            answer,
        )
    }

    @Test
    fun `refuses a drag with two to parameters`() {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val registry = cdbToolRegistry(harness.toolsAnswering(CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW)))

        val outcome = registry.find("drag")?.call(arguments("""{"text":"A","to":"B","toTag":"b"}"""))

        assertEquals(ToolOutcome.InvalidArguments("Give at most one of \"to\" and \"toTag\"."), outcome)
    }

    @Test
    fun `names the drag end parameters when no end is given`() {
        val answer =
            harness
                .toolsAnswering(
                    CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW),
                ).drag(DragRequest(PointerGestureRequest(text = "A")))

        val expected = "Give exactly one of \"to\", \"toTag\", \"toAt\" or \"toMark\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `names both index parameters when several elements match a drag end`() {
        val drag = DragRequest(PointerGestureRequest(text = "Settings"), toTag = "done")

        val answer = harness.toolsAnswering(failed(SEVERAL_MATCHES)).drag(drag)

        val expected = "2 elements match in Notes (pid 101); use \"index\" or \"toIndex\" to pick one:"
        assertEquals(expected, firstLineOf(answer))
    }

    @Test
    fun `drags from one numbered element to another`() {
        harness.marks.save(harness.notes, TWELVE_MARKS)

        harness
            .toolsAnswering(
                CommandResult.Dragged(null, null),
            ).drag(DragRequest(PointerGestureRequest(mark = 1), toMark = 12))

        val drag = harness.sent.single() as Command.Drag
        assertEquals(TapTarget.ByMark(1, TWELVE_MARKS.marks.first().element), drag.from)
        assertEquals(TapTarget.ByMark(12, SAVE_ELEMENT), drag.to)
    }

    @Test
    fun `drags through the via points`() {
        val via = listOf(TapTarget.At(10.0, 20.0), TapTarget.At(30.0, 40.0))
        val request = DragRequest(PointerGestureRequest(text = "Settings"), toTag = "done", via = via)

        harness.toolsAnswering(CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW)).drag(request)

        assertEquals(listOf(Point(10.0, 20.0), Point(30.0, 40.0)), (harness.sent.single() as Command.Drag).via)
    }

    @Test
    fun `refuses fewer steps than segments`() {
        val via = listOf(TapTarget.At(10.0, 20.0))
        val request = DragRequest(PointerGestureRequest(text = "Settings"), toTag = "done", via = via, steps = 1)

        val answer = harness.toolsAnswering(CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW)).drag(request)

        val expected = "\"steps\" 1 is fewer than the 2 segments of the path; give at least 2."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), harness.sent)
    }

    private fun arguments(json: String): JsonObject = (parseJson(json) as JsonParseResult.Parsed).value as JsonObject

    @Test
    fun `sends the requested wait with a drag`() {
        val request = DragRequest(PointerGestureRequest(text = "Settings", waitMs = 9_000), toTag = "done")

        harness.toolsAnswering(CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW)).drag(request)

        assertEquals(listOf(9_000L), harness.sent.map { command -> (command as Command.Drag).targetWaitMs })
    }

    @Test
    fun `sends noScroll with a drag`() {
        val request = DragRequest(PointerGestureRequest(tag = "card", noScroll = true), toTag = "done")

        harness.toolsAnswering(CommandResult.Dragged(GESTURE_SETTINGS, LATER_ROW)).drag(request)

        assertEquals(listOf(false), harness.sent.map { command -> (command as Command.Drag).scrollIntoView })
    }
}
