package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.gesture.SAVE_ELEMENT
import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.cli.gesture.failed
import com.mitsinsar.cdb.mcp.tools.cdb.ScrollRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class ScrollCallsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { GestureCallsHarness(home) }

    @Test
    fun `sends the role of a scroll container and of the element it scrolls to`() {
        val request = ScrollRequest(until = "^Row", regex = true, inText = "^List", inRole = "list", inRegex = true)

        harness.toolsAnswering(CommandResult.ScrolledTo(LATER_ROW, steps = 1)).scroll(request)

        val until = TapTarget.ByText("^Row", TextMatch.REGEX, index = null)
        val container = TapTarget.ByText("^List", TextMatch.REGEX, index = null, role = "list")
        val expected =
            Command.ScrollUntil(
                until,
                container,
                window = null,
                ScrollDirection.DOWN,
                SCROLL_UNTIL_DEFAULT_MAX_STEPS,
                SCROLL_UNTIL_DEFAULT_TIMEOUT_MS,
            )
        assertEquals(listOf<Command>(expected), harness.sent)
    }

    @Test
    fun `names the container parameters when a scroll container gives regex without text`() {
        val scroll = ScrollRequest(inTag = "rows", inRegex = true)

        val answer = harness.toolsAnswering(CommandResult.Scrolled(null, 3)).scroll(scroll)

        val expected = "\"inRegex\" reads the text of \"in\" as a pattern, so it needs \"in\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `reads a scroll until call`() {
        val result = CommandResult.ScrolledTo(LATER_ROW, steps = 12)

        val answer =
            harness
                .toolsAnswering(
                    result,
                ).scroll(ScrollRequest(until = "Row 40", inTag = "rows", timeoutMs = 4_000))

        val until = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)
        val rows = TapTarget.ByTag("rows", index = null)
        val expected = Command.ScrollUntil(until, rows, window = null, ScrollDirection.DOWN, 50, 4_000)
        assertEquals(listOf<Command>(expected), harness.sent)
        assertEquals(ToolAnswer.Succeeded("Scrolled to text \"Row 40\" in 12 steps", encoded(result)), answer)
    }

    @Test
    fun `scrolls by the default steps when only a direction is given`() {
        val result = CommandResult.Scrolled(container = null, steps = 3)

        val answer = harness.toolsAnswering(result).scroll(ScrollRequest(direction = ScrollDirection.UP))

        assertEquals(listOf<Command>(Command.Scroll(null, null, ScrollDirection.UP, steps = 3)), harness.sent)
        assertEquals(ToolAnswer.Succeeded("Scrolled up 3 steps", encoded(result)), answer)
    }

    @Test
    fun `names steps and until when a scroll gives both`() {
        val answer =
            harness
                .toolsAnswering(
                    CommandResult.Scrolled(null, 3),
                ).scroll(ScrollRequest(steps = 5, until = "Row 40"))

        val expected = "\"steps\" does not go with \"until\"; \"until\" scrolls until the element shows."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `names the container parameters when a scroll gives two`() {
        val answer =
            harness
                .toolsAnswering(
                    CommandResult.Scrolled(null, 3),
                ).scroll(ScrollRequest(inText = "A", inTag = "b"))

        assertEquals(ToolAnswer.InvalidArguments("Give at most one of \"in\" and \"inTag\"."), answer)
    }

    @Test
    fun `names the container index parameter when several containers match a scroll`() {
        val answer = harness.toolsAnswering(failed(SEVERAL_MATCHES)).scroll(ScrollRequest(inTag = "rows"))

        assertEquals("2 elements match in Notes (pid 101); use \"inIndex\" to pick one:", firstLineOf(answer))
    }

    @Test
    fun `scrolls inside a numbered element`() {
        harness.marks.save(harness.notes, TWELVE_MARKS)

        harness.toolsAnswering(CommandResult.Scrolled(null, 3)).scroll(ScrollRequest(inMark = 12))

        assertEquals(TapTarget.ByMark(12, SAVE_ELEMENT), (harness.sent.single() as Command.Scroll).container)
    }

    @Test
    fun `sends the default wait with a scroll container`() {
        harness.toolsAnswering(CommandResult.Scrolled(null, 3)).scroll(ScrollRequest(inTag = "rows"))

        val sentWaits = harness.sent.map { command -> (command as Command.Scroll).targetWaitMs }
        assertEquals(listOf(DEFAULT_TARGET_WAIT_MS), sentWaits)
    }

    @Test
    fun `refuses waitMs on a scroll without a container`() {
        val answer = harness.toolsAnswering(CommandResult.Scrolled(null, 3)).scroll(ScrollRequest(waitMs = 5_000))

        val expected = "\"waitMs\" needs a target: add \"in\", \"inTag\" or \"inMark\""
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `refuses waitMs on a scroll until`() {
        val scroll = ScrollRequest(until = "Row 40", waitMs = 5_000)

        val answer = harness.toolsAnswering(CommandResult.ScrolledTo(LATER_ROW, steps = 1)).scroll(scroll)

        val expected = "\"waitMs\" does not go with \"until\"; \"until\" waits up to \"timeoutMs\" for its element."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }
}
