package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val rowTarget = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)
private val validRequest =
    Command.ScrollUntil(
        target = rowTarget,
        container = TapTarget.ByTag("rows", index = null),
        window = null,
        direction = ScrollDirection.DOWN,
        maxSteps = SCROLL_UNTIL_DEFAULT_MAX_STEPS,
        timeoutMs = SCROLL_UNTIL_DEFAULT_TIMEOUT_MS,
    )

class ScrollUntilRequestCheckTest {
    @Test
    fun `accepts a request within the limits`() {
        val check = checkScrollUntil(validRequest)

        assertEquals(ScrollUntilCheck.Accepted, check)
    }

    @Test
    fun `refuses more steps than the limit`() {
        val check = checkScrollUntil(validRequest.copy(maxSteps = SCROLL_UNTIL_MAX_STEPS + 1))

        assertEquals(ScrollUntilCheck.Refused("Scrolling up to 501 steps is outside 1..500 steps"), check)
    }

    @Test
    fun `refuses zero steps`() {
        val check = checkScrollUntil(validRequest.copy(maxSteps = 0))

        assertEquals(ScrollUntilCheck.Refused("Scrolling up to 0 steps is outside 1..500 steps"), check)
    }

    @Test
    fun `refuses a timeout that is not positive`() {
        val check = checkScrollUntil(validRequest.copy(timeoutMs = 0))

        assertEquals(ScrollUntilCheck.Refused("A timeout of 0 ms is too short; give one above 0 ms"), check)
    }

    @Test
    fun `refuses a target with an index`() {
        val check = checkScrollUntil(validRequest.copy(target = rowTarget.copy(index = 1)))

        assertEquals(ScrollUntilCheck.Refused(INDEX_REFUSED_MESSAGE), check)
    }

    @Test
    fun `refuses a target given as a point`() {
        val check = checkScrollUntil(validRequest.copy(target = TapTarget.At(x = 1.0, y = 1.0)))

        assertEquals(ScrollUntilCheck.Refused(POINT_REFUSED_MESSAGE), check)
    }

    @Test
    fun `refuses a container given as a point`() {
        val check = checkScrollUntil(validRequest.copy(container = TapTarget.At(x = 1.0, y = 1.0)))

        assertEquals(ScrollUntilCheck.Refused(POINT_REFUSED_MESSAGE), check)
    }
}
