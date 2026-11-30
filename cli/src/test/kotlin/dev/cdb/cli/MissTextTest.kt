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
    fun `names both ends of a drag with a point end as coordinates`() {
        val drag = Command.Drag(TapTarget.ByTag("card", index = null), TapTarget.At(480.0, 300.5), null, 10, 300L)

        val message = MissText.noElementAtDragEnds(drag, "Notes", emptyList())

        assertEquals("No element matches both ends of the drag in Notes: from tag \"card\", to 480,300.5.", message)
    }
}
