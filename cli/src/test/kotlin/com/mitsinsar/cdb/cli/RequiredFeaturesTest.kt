package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_REGEX
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_ROLE
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RequiredFeaturesTest {
    private val save = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
    private val saveMark =
        TapTarget.ByMark(12, MarkedElement("push button", "Save", null, 0, Bounds(0.0, 295.0, 101.0, 36.0)))

    @Test
    fun `requires the role feature for a role anywhere in the command`() {
        val drag =
            Command.Drag(
                save,
                TapTarget.ByRole("list", index = null),
                window = null,
                steps = 10,
                durationMs = 300,
            )

        assertEquals(setOf(FEATURE_SELECTOR_ROLE), requiredFeatures(drag))
    }

    @Test
    fun `requires the regex feature for a pattern in a scroll container`() {
        val container = TapTarget.ByText("^Results", TextMatch.REGEX, index = null)
        val scroll = Command.Scroll(container, window = null, ScrollDirection.DOWN, steps = 3)

        assertEquals(setOf(FEATURE_SELECTOR_REGEX), requiredFeatures(scroll))
    }

    @Test
    fun `requires both features for a pattern narrowed by a role`() {
        val target = TapTarget.ByText("^Save", TextMatch.REGEX, index = null, role = "button")
        val wait = Command.Wait(WaitCondition.Appears(target), window = null, 1_000, 100, 300)

        assertEquals(setOf(FEATURE_SELECTOR_ROLE, FEATURE_SELECTOR_REGEX), requiredFeatures(wait))
    }

    @Test
    fun `requires the role feature for a tag narrowed by a role in a scroll-until container`() {
        val container = TapTarget.ByTag("results", index = null, role = "list")
        val scrollUntil = Command.ScrollUntil(save, container, null, ScrollDirection.DOWN, 10, 1_000)

        assertEquals(setOf(FEATURE_SELECTOR_ROLE), requiredFeatures(scrollUntil))
    }

    @Test
    fun `requires nothing for plain text and points`() {
        val drag = Command.Drag(save, TapTarget.At(1.0, 2.0), window = null, steps = 10, durationMs = 300)

        assertEquals(emptySet<String>(), requiredFeatures(drag))
    }

    @Test
    fun `requires the mark feature for a mark target`() {
        val tap = Command.Tap(saveMark, window = null)
        val drag = Command.Drag(save, saveMark, window = null, steps = 10, durationMs = 300)

        assertEquals(setOf(FEATURE_SELECTOR_MARK), requiredFeatures(tap))
        assertEquals(setOf(FEATURE_SELECTOR_MARK), requiredFeatures(drag))
    }

    @Test
    fun `requires the tree feature for a screenshot with its tree`() {
        val screenshot = Command.Screenshot(window = null, withTree = true)

        assertEquals(setOf(FEATURE_SCREENSHOT_TREE), requiredFeatures(screenshot))
    }

    @Test
    fun `requires nothing for a plain screenshot`() {
        assertEquals(emptySet<String>(), requiredFeatures(Command.Screenshot(window = null)))
    }

    @Test
    fun `asks for no feature for process info`() {
        assertEquals(emptySet<String>(), requiredFeatures(Command.ProcessInfo(withThreads = true)))
    }

    @Test
    fun `requires the clear field feature for an empty text`() {
        val clear = Command.Type("", save, window = null, clear = true)

        assertEquals(setOf(FEATURE_CLEAR_FIELD), requiredFeatures(clear))
    }

    @Test
    fun `needs drag via for a path`() {
        val drag = Command.Drag(save, save, window = null, steps = 10, durationMs = 300L, via = listOf(Point(1.0, 2.0)))

        assertEquals(setOf(FEATURE_DRAG_VIA), requiredFeatures(drag))
    }

    @Test
    fun `needs nothing new for a straight drag`() {
        val drag = Command.Drag(save, save, window = null, steps = 10, durationMs = 300L)

        assertEquals(emptySet<String>(), requiredFeatures(drag))
    }
}
