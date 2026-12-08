package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.protocol.request.CLIPBOARD_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DRAG_ENDS
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.LONGEST_STEP_SETTLE_MS
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.STOPPED_SCROLL_RECHECK_MS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.wireName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val point = TapTarget.At(10.0, 20.0)
private val rows = TapTarget.ByTag("rows", index = null)
private const val TARGET_WAIT_MS = 3_000L
private const val SCROLL_ALLOWANCE_MS =
    SCROLL_TO_DEFAULT_MAX_STEPS * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS) + STOPPED_SCROLL_RECHECK_MS
private val commandsWithTargetWait: List<(Long) -> Command> =
    listOf(
        { waitMs -> Command.Tap(point, window = null, waitMs) },
        { waitMs -> Command.DoubleTap(point, window = null, waitMs) },
        { waitMs -> Command.RightClick(point, window = null, waitMs) },
        { waitMs -> Command.Hover(point, window = null, waitMs) },
        { waitMs -> Command.LongPress(point, window = null, holdMs = 500L, waitMs) },
        { waitMs -> Command.Drag(point, rows, window = null, steps = 10, durationMs = 300L, targetWaitMs = waitMs) },
        { waitMs -> Command.Scroll(rows, window = null, ScrollDirection.DOWN, steps = 3, waitMs) },
        { waitMs -> Command.Type("hi", rows, window = null, targetWaitMs = waitMs) },
        { waitMs -> Command.Key(listOf(KeyPress(KeyName.ENTER)), rows, window = null, waitMs) },
        { waitMs -> Command.Paste("hi", rows, window = null, restore = true, targetWaitMs = waitMs) },
    )

class AnswerReadTimeoutTest {
    @Test
    fun `waits the hold longer than a request for a long press`() {
        val longPress = Command.LongPress(point, window = null, holdMs = 2_500L)

        assertEquals(REQUEST_TIMEOUT_MS + 2_500L + SCROLL_ALLOWANCE_MS, readTimeoutOf(longPress))
    }

    @Test
    fun `waits for every input step of a scroll`() {
        val scroll = Command.Scroll(rows, window = null, ScrollDirection.DOWN, steps = 7)

        assertEquals(REQUEST_TIMEOUT_MS + 7 * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS), readTimeoutOf(scroll))
    }

    @Test
    fun `allows scroll to its steps and a check again when it stays put`() {
        val scrollTo = Command.ScrollTo(rows, window = null, maxSteps = 9, targetWaitMs = NO_TARGET_WAIT_MS)

        val stepsMs = 9 * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS)
        assertEquals(REQUEST_TIMEOUT_MS + stepsMs + STOPPED_SCROLL_RECHECK_MS, readTimeoutOf(scrollTo))
    }

    @Test
    fun `allows an element command its scroll into view`() {
        val tap = Command.Tap(point, window = null, NO_TARGET_WAIT_MS, scrollIntoView = true)

        assertEquals(REQUEST_TIMEOUT_MS + SCROLL_ALLOWANCE_MS, readTimeoutOf(tap))
    }

    @Test
    fun `adds no scroll allowance with scrollIntoView off`() {
        val tap = Command.Tap(point, window = null, NO_TARGET_WAIT_MS, scrollIntoView = false)

        assertEquals(REQUEST_TIMEOUT_MS, readTimeoutOf(tap))
    }

    @Test
    fun `waits the timeout and the answer margin for a scroll until`() {
        val scrollUntil = Command.ScrollUntil(point, rows, null, ScrollDirection.UP, maxSteps = 20, timeoutMs = 4_000L)

        assertEquals(4_000L + WAIT_ANSWER_MARGIN_MS, readTimeoutOf(scrollUntil))
    }

    @Test
    fun `adds the target wait to a tap's read timeout`() {
        val tap = Command.Tap(point, window = null, targetWaitMs = 3_000L)

        assertEquals(REQUEST_TIMEOUT_MS + 3_000L + SCROLL_ALLOWANCE_MS, readTimeoutOf(tap))
    }

    @Test
    fun `adds the target wait to a drag's read timeout`() {
        val drag = Command.Drag(point, rows, window = null, steps = 10, durationMs = 1_200L, targetWaitMs = 3_000L)

        assertEquals(REQUEST_TIMEOUT_MS + 1_200L + 3_000L + DRAG_ENDS * SCROLL_ALLOWANCE_MS, readTimeoutOf(drag))
    }

    @Test
    fun `adds the target wait to a type's read timeout`() {
        val type = Command.Type("hi", rows, window = null, targetWaitMs = 3_000L)

        val inputSteps = 2 * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS)
        assertEquals(REQUEST_TIMEOUT_MS + inputSteps + 3_000L + SCROLL_ALLOWANCE_MS, readTimeoutOf(type))
    }

    @Test
    fun `adds the target wait to the read timeout of every command that carries one`() {
        val extraByCommand =
            commandsWithTargetWait.associate { commandWith ->
                val waiting = commandWith(TARGET_WAIT_MS)
                waiting.wireName to readTimeoutOf(waiting) - readTimeoutOf(commandWith(NO_TARGET_WAIT_MS))
            }

        assertEquals(commandsWithTargetWait.size, extraByCommand.size)
        assertEquals(extraByCommand.mapValues { TARGET_WAIT_MS }, extraByCommand)
    }

    @Test
    fun `waits the duration and a scroll allowance for each end of a drag`() {
        val drag = Command.Drag(point, rows, window = null, steps = 10, durationMs = 1_200L)

        assertEquals(REQUEST_TIMEOUT_MS + 1_200L + DRAG_ENDS * SCROLL_ALLOWANCE_MS, readTimeoutOf(drag))
    }

    @Test
    fun `waits one request and the scroll allowance for a double tap, a right click and a hover`() {
        val commands =
            listOf(Command.DoubleTap(point, null), Command.RightClick(point, null), Command.Hover(point, null))

        assertEquals(List(commands.size) { REQUEST_TIMEOUT_MS + SCROLL_ALLOWANCE_MS }, commands.map(::readTimeoutOf))
    }

    @Test
    fun `waits every clipboard call and input step of a paste into a target`() {
        val paste = Command.Paste("hi", rows, window = null, restore = true)

        val expected =
            REQUEST_TIMEOUT_MS + PASTE_CLIPBOARD_WAITS * CLIPBOARD_TIMEOUT_MS +
                2 * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS) + SCROLL_ALLOWANCE_MS
        assertEquals(expected, readTimeoutOf(paste))
    }

    @Test
    fun `waits the clipboard calls and the chord of a paste into the focused element`() {
        val paste = Command.Paste("hi", target = null, window = null, restore = false)

        val expected =
            REQUEST_TIMEOUT_MS + PASTE_CLIPBOARD_WAITS * CLIPBOARD_TIMEOUT_MS + LONGEST_STEP_SETTLE_MS +
                INPUT_STEP_SENDING_MS + SCROLL_ALLOWANCE_MS
        assertEquals(expected, readTimeoutOf(paste))
    }

    @Test
    fun `waits for a window close as long as its timeout and the margin`() {
        val close = Command.ChangeWindow(window = null, WindowChange.Close(timeoutMs = 7_000L))

        assertEquals(7_000L + WAIT_ANSWER_MARGIN_MS, readTimeoutOf(close))
    }

    @Test
    fun `gives a hook command time for two ui thread timeouts`() {
        val readState = Command.ReadState(StateSelection.All)

        assertEquals(REQUEST_TIMEOUT_MS + HOOK_ANSWER_MARGIN_MS, readTimeoutOf(readState))
    }
}
