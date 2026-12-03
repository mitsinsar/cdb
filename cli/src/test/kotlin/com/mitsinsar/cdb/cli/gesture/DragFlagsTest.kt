package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val dropZone = TapTarget.ByText("Drop zone", TextMatch.EXACT, index = null)
private val point = TapTarget.At(480.0, 300.0)

class DragFlagsTest {
    @Test
    fun `chooses the point end when only a point is given`() {
        val choice = chooseDragEnd(DragEndFlags(element = null, point = point), DRAG_END_FLAGS)

        assertEquals(TapDraftChoice.Chosen(TargetDraft.Given(point)), choice)
    }

    @Test
    fun `chooses the element end when only an element is given`() {
        val choice = chooseDragEnd(DragEndFlags(element = TargetDraft.Given(dropZone), point = null), DRAG_END_FLAGS)

        assertEquals(TapDraftChoice.Chosen(TargetDraft.Given(dropZone)), choice)
    }

    @Test
    fun `refuses a drag when no end is given`() {
        val choice = chooseDragEnd(DragEndFlags(element = null, point = null), DRAG_END_FLAGS)

        assertEquals(TapDraftChoice.Invalid(TapTargetText.needsOneTarget(DRAG_END_FLAGS)), choice)
    }

    @Test
    fun `refuses a drag when both an element and a point end are given`() {
        val choice = chooseDragEnd(DragEndFlags(element = TargetDraft.Given(dropZone), point = point), DRAG_END_FLAGS)

        assertEquals(TapDraftChoice.Invalid(TapTargetText.needsOneTarget(DRAG_END_FLAGS)), choice)
    }
}
