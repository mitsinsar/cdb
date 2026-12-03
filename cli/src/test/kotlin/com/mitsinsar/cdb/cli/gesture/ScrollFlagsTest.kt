package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ScrollText
import com.mitsinsar.cdb.cli.input.InputDraftChoice
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.chooseInputDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_DEFAULT_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val noLimits = ScrollLimits(steps = null, maxSteps = null, timeoutMs = null)
private val noFlags = ScrollFlags(direction = null, until = null, window = null, limits = noLimits)
private val laterRow = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)

class ScrollFlagsTest {
    @Test
    fun `defaults to scrolling down three steps`() {
        val choice = chooseScroll(noFlags, SCROLL_FLAGS)

        val scroll = Command.Scroll(container = null, window = null, ScrollDirection.DOWN, SCROLL_DEFAULT_STEPS)
        assertEquals(ScrollChoice.Steps(scroll), choice)
    }

    @Test
    fun `scrolls until the element shows with the default limits when until is given`() {
        val choice = chooseScroll(noFlags.copy(until = laterRow), SCROLL_FLAGS)

        val scrollUntil =
            Command.ScrollUntil(
                laterRow,
                container = null,
                window = null,
                ScrollDirection.DOWN,
                SCROLL_UNTIL_DEFAULT_MAX_STEPS,
                SCROLL_UNTIL_DEFAULT_TIMEOUT_MS,
            )
        assertEquals(ScrollChoice.Until(scrollUntil), choice)
    }

    @Test
    fun `refuses steps when until is given`() {
        val choice = chooseScroll(noFlags.copy(until = laterRow, limits = noLimits.copy(steps = 5)), SCROLL_FLAGS)

        assertEquals(ScrollChoice.Invalid(ScrollText.stepsWithUntil(SCROLL_FLAGS.steps, SCROLL_FLAGS.until)), choice)
    }

    @Test
    fun `refuses max steps when until is not given`() {
        val choice = chooseScroll(noFlags.copy(limits = noLimits.copy(maxSteps = 20)), SCROLL_FLAGS)

        assertEquals(ScrollChoice.Invalid(ScrollText.needsUntil(SCROLL_FLAGS.maxSteps, SCROLL_FLAGS.until)), choice)
    }

    @Test
    fun `refuses a timeout when until is not given`() {
        val choice = chooseScroll(noFlags.copy(limits = noLimits.copy(timeoutMs = 2_000L)), SCROLL_FLAGS)

        assertEquals(ScrollChoice.Invalid(ScrollText.needsUntil(SCROLL_FLAGS.timeout, SCROLL_FLAGS.until)), choice)
    }

    @Test
    fun `refuses an in mark with in tag`() {
        val selector =
            ElementSelector(null, isSubstringMatch = false, isRegex = false, tag = "rows", role = null, index = null)

        val choice = chooseInputDraft(InputTargetInput(selector, mark = 1), IN_FLAGS.targetNames)

        assertEquals(InputDraftChoice.Invalid("Give at most one of --in, --in-tag and --in-mark."), choice)
    }
}
