package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val APP_LABEL = "SampleAppKt (pid 4812)"
private const val RETAKE = "cdb screenshot --marks"

class MissTextTest {
    private val saveMark =
        TapTarget.ByMark(12, MarkedElement("push button", "Save", null, 0, Bounds(0.0, 295.0, 101.0, 36.0)))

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

        assertEquals("An end of the drag matches no element in Notes: from tag \"card\", to 480,300.5.", message)
    }

    @Test
    fun `says a marked element moved and what is there now`() {
        val message = MissText.markMoved(MarkMiss(saveMark, APP_LABEL, listOf("Saved")), RETAKE)

        assertEquals(
            "Element 12 (push button \"Save\") is no longer where the numbered screenshot showed it in " +
                "SampleAppKt (pid 4812): the screen changed. Now there: \"Saved\". " +
                "Take a new numbered screenshot: cdb screenshot --marks",
            message,
        )
    }

    @Test
    fun `says nothing is there now`() {
        val message = MissText.markMoved(MarkMiss(saveMark, APP_LABEL, emptyList()), RETAKE)

        assertEquals(
            "Element 12 (push button \"Save\") is no longer where the numbered screenshot showed it in " +
                "SampleAppKt (pid 4812): the screen changed. Nothing is there now. " +
                "Take a new numbered screenshot: cdb screenshot --marks",
            message,
        )
    }
}
