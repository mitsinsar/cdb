package dev.cdb.cli

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MissTextTest {
    @Test
    fun `escapes quotes in the text selector and the closest names`() {
        val target = TapTarget.ByText("Say \"hi\"", TextMatch.EXACT, index = null)

        val message = MissText.noElementWithText(target, "Notes", listOf("Say \"hello\""))

        assertEquals("No element \"Say \\\"hi\\\"\" in Notes. Closest: \"Say \\\"hello\\\"\"", message)
    }

    @Test
    fun `escapes a newline in a window title`() {
        val message = MissText.noWindowTitled("Main\nWindow", "Notes", emptyList())

        assertEquals("No window \"Main\\nWindow\" in Notes.", message)
    }

    @Test
    fun `escapes quotes in a tag`() {
        val message = MissText.noElementTagged("save\"", "Notes", emptyList())

        assertEquals("No element tagged \"save\\\"\" in Notes.", message)
    }

    @Test
    fun `escapes quotes in a contained text`() {
        val target = TapTarget.ByText("\"", TextMatch.CONTAINS, index = null)

        val message = MissText.noElementWithText(target, "Notes", emptyList())

        assertEquals("No element containing \"\\\"\" in Notes.", message)
    }

    @Test
    fun `words the end of a scroll with the container, the steps and the target`() {
        val target = TapTarget.ByText("Row 99", TextMatch.EXACT, index = null)
        val miss = ScrollMiss(target, TapTarget.ByTag("rows", index = null), steps = 12)

        val message = MissText.endOfScroll(miss, "Notes", listOf("Row 19", "Row 29"))

        val expected =
            "Scrolled to the end of the element with tag \"rows\" in 12 steps without finding text \"Row 99\" " +
                "in Notes. Closest: \"Row 19\", \"Row 29\""
        assertEquals(expected, message)
    }

    @Test
    fun `words the end of a window scroll of one step`() {
        val target = TapTarget.ByTag("save", index = null)

        val message = MissText.endOfScroll(ScrollMiss(target, container = null, steps = 1), "Notes", emptyList())

        assertEquals("Scrolled to the end of the window in 1 step without finding tag \"save\" in Notes.", message)
    }

    @Test
    fun `names both ends of a drag with a point end as coordinates`() {
        val drag = Command.Drag(TapTarget.ByTag("card", index = null), TapTarget.At(480.0, 300.5), null, 10, 300L)

        val message = MissText.noElementAtDragEnds(drag, "Notes", emptyList())

        assertEquals("No element matches both ends of the drag in Notes: from tag \"card\", to 480,300.5.", message)
    }
}
