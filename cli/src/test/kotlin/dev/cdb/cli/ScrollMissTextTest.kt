package dev.cdb.cli

import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScrollMissTextTest {
    @Test
    fun `words the end of a scroll with the container, the steps and the target`() {
        val target = TapTarget.ByText("Row 99", TextMatch.EXACT, index = null)
        val miss = ScrollMiss(target, TapTarget.ByTag("rows", index = null), steps = 12)

        val message = ScrollMissText.endOfScroll(miss, "Notes", listOf("Row 19", "Row 29"))

        val expected =
            "Scrolled to the end of the element with tag \"rows\" in 12 steps without finding text \"Row 99\" " +
                "in Notes. Closest: \"Row 19\", \"Row 29\""
        assertEquals(expected, message)
    }

    @Test
    fun `words the end of a window scroll of one step`() {
        val target = TapTarget.ByTag("save", index = null)

        val message = ScrollMissText.endOfScroll(ScrollMiss(target, container = null, steps = 1), "Notes", emptyList())

        assertEquals("Scrolled to the end of the window in 1 step without finding tag \"save\" in Notes.", message)
    }
}
