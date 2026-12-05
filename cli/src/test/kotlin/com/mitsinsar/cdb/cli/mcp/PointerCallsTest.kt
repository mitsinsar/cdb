package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.gesture.TWELVE_MARKS
import com.mitsinsar.cdb.cli.gesture.failed
import com.mitsinsar.cdb.cli.text.summarize
import com.mitsinsar.cdb.mcp.tools.cdb.LongPressRequest
import com.mitsinsar.cdb.mcp.tools.cdb.PointerGestureRequest
import com.mitsinsar.cdb.mcp.tools.cdb.TapRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.LONG_PRESS_DEFAULT_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class PointerCallsTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy { GestureCallsHarness(home) }

    @Test
    fun `double-taps the element the agent reports`() {
        val result = CommandResult.DoubleTapped(GESTURE_SETTINGS)

        val answer = harness.toolsAnswering(result).doubleTap(PointerGestureRequest(text = "Settings"))

        val target = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)
        assertEquals(
            listOf<Command>(Command.DoubleTap(target, window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            harness.sent,
        )
        assertEquals(ToolAnswer.Succeeded("Double-tapped ${summarize(GESTURE_SETTINGS)}", encoded(result)), answer)
    }

    @Test
    fun `sends the role and regex of a tap target`() {
        val result = CommandResult.DoubleTapped(GESTURE_SETTINGS)

        harness
            .toolsAnswering(
                result,
            ).doubleTap(PointerGestureRequest(text = "^Set", role = "push button", regex = true))

        val target = TapTarget.ByText("^Set", TextMatch.REGEX, index = null, role = "push button")
        assertEquals(
            listOf<Command>(Command.DoubleTap(target, window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            harness.sent,
        )
    }

    @Test
    fun `refuses regex without text, naming the parameters`() {
        val hover = PointerGestureRequest(tag = "a", regex = true)

        val answer = harness.toolsAnswering(CommandResult.Hovered(GESTURE_SETTINGS)).hover(hover)

        val expected = "\"regex\" reads the text of \"text\" as a pattern, so it needs \"text\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), harness.sent)
    }

    @Test
    fun `fails when the agent answers with another kind of result`() {
        val answer =
            harness
                .toolsAnswering(
                    CommandResult.Hovered(GESTURE_SETTINGS),
                ).rightClick(PointerGestureRequest(text = "Settings"))

        assertEquals(true, answer is ToolAnswer.Failed)
    }

    @Test
    fun `names the mcp parameters when a hover has no target`() {
        val answer = harness.toolsAnswering(CommandResult.Hovered(GESTURE_SETTINGS)).hover(PointerGestureRequest())

        assertEquals(ToolAnswer.InvalidArguments("Give exactly one of \"text\", \"tag\", \"at\" or \"mark\"."), answer)
    }

    @Test
    fun `holds a long press for the default time when no hold is given`() {
        val result = CommandResult.LongPressed(GESTURE_SETTINGS)

        val answer = harness.toolsAnswering(result).longPress(LongPressRequest(PointerGestureRequest(tag = "photo")))

        val target = TapTarget.ByTag("photo", index = null)
        assertEquals(
            listOf<Command>(
                Command.LongPress(target, window = null, LONG_PRESS_DEFAULT_MS, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            ),
            harness.sent,
        )
        assertEquals(ToolAnswer.Succeeded("Long-pressed ${summarize(GESTURE_SETTINGS)}", encoded(result)), answer)
    }

    @Test
    fun `says how many steps a tap scrolled before it`() {
        val result = CommandResult.Tapped(GESTURE_SETTINGS, scrolledSteps = 4)

        val answer = harness.toolsAnswering(result).tap(TapRequest(text = "Settings"))

        val expected = "Tapped ${summarize(GESTURE_SETTINGS)} after scrolling 4 steps"
        assertEquals(ToolAnswer.Succeeded(expected, encoded(result)), answer)
    }

    @Test
    fun `says how many steps a long press scrolled before it`() {
        val result = CommandResult.LongPressed(GESTURE_SETTINGS, scrolledSteps = 2)

        val answer = harness.toolsAnswering(result).longPress(LongPressRequest(PointerGestureRequest(tag = "photo")))

        val expected = "Long-pressed ${summarize(GESTURE_SETTINGS)} after scrolling 2 steps"
        assertEquals(ToolAnswer.Succeeded(expected, encoded(result)), answer)
    }

    @Test
    fun `names the index parameter when several elements match a gesture`() {
        val answer = harness.toolsAnswering(failed(SEVERAL_MATCHES)).doubleTap(PointerGestureRequest(text = "Settings"))

        assertEquals("2 elements match in Notes (pid 101); use \"index\" to pick one:", firstLineOf(answer))
    }

    @Test
    fun `rejects a mark with a text`() {
        val answer =
            harness
                .toolsAnswering(
                    CommandResult.Tapped(GESTURE_SETTINGS),
                ).tap(TapRequest(text = "Settings", mark = 1))

        val expected = "Give exactly one of \"text\", \"tag\", \"at\" or \"mark\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), harness.sent)
    }

    @Test
    fun `reports a numbered element that changed`() {
        harness.marks.save(harness.notes, TWELVE_MARKS)

        val answer = harness.toolsAnswering(failed(AgentError.NotFound(listOf("Saved")))).tap(TapRequest(mark = 12))

        val message = (answer as ToolAnswer.Failed).message
        assertTrue(message.startsWith("Element 12 (push button \"Save\") is no longer where"), message)
        assertTrue(message.endsWith("Take a new numbered screenshot: call screenshot with marks: true"), message)
    }

    @Test
    fun `sends the default wait with a tap`() {
        harness.toolsAnswering(CommandResult.Tapped(GESTURE_SETTINGS)).tap(TapRequest(text = "Settings"))

        val target = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)
        assertEquals(listOf<Command>(Command.Tap(target, window = null, DEFAULT_TARGET_WAIT_MS)), harness.sent)
    }

    @Test
    fun `sends the requested wait with a hover`() {
        harness
            .toolsAnswering(
                CommandResult.Hovered(GESTURE_SETTINGS),
            ).hover(PointerGestureRequest(tag = "a", waitMs = 0))

        val sentWaits = harness.sent.map { command -> (command as Command.Hover).targetWaitMs }
        assertEquals(listOf(0L), sentWaits)
    }

    @Test
    fun `says it waited when the element is still missing`() {
        val answer =
            harness
                .toolsAnswering(failed(AgentError.NotFound(listOf("Saved"))))
                .tap(TapRequest(text = "Setings", waitMs = 5_000))

        val message = (answer as ToolAnswer.Failed).message
        assertTrue(message.contains("after waiting 5s"), message)
    }

    @Test
    fun `leaves out the wait note when the agent can wait`() {
        val answer =
            harness
                .toolsAnswering(
                    failed(AgentError.NotFound(listOf("Saved"))),
                ).tap(TapRequest(text = "Setings"))

        val message = (answer as ToolAnswer.Failed).message
        assertTrue(!message.contains("cannot wait"), message)
    }

    @Test
    fun `sends noScroll with a tap`() {
        harness
            .toolsAnswering(
                CommandResult.Tapped(GESTURE_SETTINGS),
            ).tap(TapRequest(text = "Settings", noScroll = true))

        val target = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)
        val expected = Command.Tap(target, window = null, DEFAULT_TARGET_WAIT_MS, scrollIntoView = false)
        assertEquals(listOf<Command>(expected), harness.sent)
    }

    @Test
    fun `sends noScroll with a hover`() {
        val request = PointerGestureRequest(tag = "a", noScroll = true)

        harness.toolsAnswering(CommandResult.Hovered(GESTURE_SETTINGS)).hover(request)

        assertEquals(listOf(false), harness.sent.map { command -> (command as Command.Hover).scrollIntoView })
    }

    @Test
    fun `sends noScroll with a long press`() {
        val request = LongPressRequest(PointerGestureRequest(tag = "photo", noScroll = true))

        harness.toolsAnswering(CommandResult.LongPressed(GESTURE_SETTINGS)).longPress(request)

        assertEquals(listOf(false), harness.sent.map { command -> (command as Command.LongPress).scrollIntoView })
    }

    @Test
    fun `scrolls into view by default`() {
        harness.toolsAnswering(CommandResult.Tapped(GESTURE_SETTINGS)).tap(TapRequest(text = "Settings"))

        assertEquals(listOf(true), harness.sent.map { command -> (command as Command.Tap).scrollIntoView })
    }
}
