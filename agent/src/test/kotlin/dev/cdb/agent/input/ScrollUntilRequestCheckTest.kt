package dev.cdb.agent.input

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import dev.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import dev.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import dev.cdb.protocol.request.ScrollDirection
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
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
        val refusal = refusalOf(validRequest)

        assertNull(refusal)
    }

    @Test
    fun `refuses more steps than the limit`() {
        val refusal = refusalOf(validRequest.copy(maxSteps = SCROLL_UNTIL_MAX_STEPS + 1))

        assertEquals("Scrolling up to 501 steps is outside 1..500 steps", refusal)
    }

    @Test
    fun `refuses a timeout that is not positive`() {
        val refusal = refusalOf(validRequest.copy(timeoutMs = 0))

        assertEquals("A timeout of 0 ms is too short; give one above 0 ms", refusal)
    }

    @Test
    fun `refuses a target with an index`() {
        val refusal = refusalOf(validRequest.copy(target = rowTarget.copy(index = 1)))

        assertEquals(INDEX_REFUSED_MESSAGE, refusal)
    }

    @Test
    fun `refuses a container given as a point`() {
        val refusal = refusalOf(validRequest.copy(container = TapTarget.At(x = 1.0, y = 1.0)))

        assertEquals(POINT_REFUSED_MESSAGE, refusal)
    }
}
