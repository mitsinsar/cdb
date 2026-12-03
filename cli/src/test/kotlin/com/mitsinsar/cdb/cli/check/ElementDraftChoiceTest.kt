package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.gesture.MARK_FLAG
import com.mitsinsar.cdb.cli.gesture.TAP_FLAGS
import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ElementDraftChoiceTest {
    private val noSelector = ElementSelector(null, false, false, null, null, null)

    @Test
    fun `chooses a number alone`() {
        val choice = chooseElementDraft(noSelector, 3, ELEMENT_FLAGS)

        assertEquals(TapDraftChoice.Chosen(TargetDraft.Numbered(3)), choice)
    }

    @Test
    fun `refuses a number with a text`() {
        val choice = chooseElementDraft(noSelector.copy(text = "Save"), 3, ELEMENT_FLAGS)

        assertEquals(TapDraftChoice.Invalid(InputText.oneTargetOrMark(TAP_FLAGS.selector, MARK_FLAG)), choice)
    }

    @Test
    fun `refuses a number with an index`() {
        val choice = chooseElementDraft(noSelector.copy(index = 1), 3, ELEMENT_FLAGS)

        assertEquals(TapDraftChoice.Invalid(SelectorText.indexWithMark("--index", MARK_FLAG)), choice)
    }
}
