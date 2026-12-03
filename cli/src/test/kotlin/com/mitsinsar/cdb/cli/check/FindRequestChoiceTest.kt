package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.gesture.TAP_FLAGS
import com.mitsinsar.cdb.cli.gesture.TapTargetInput
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.protocol.request.TapTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FindRequestChoiceTest {
    private val noSelector = ElementSelector(null, false, false, null, null, null)
    private val point = TapTarget.At(50.0, 20.0)

    @Test
    fun `chooses a point alone`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector, point, mark = null), TAP_FLAGS)

        assertEquals(FindRequestChoice.Chosen(FindKind.AtPoint(point)), choice)
    }

    @Test
    fun `refuses a point with a text`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector.copy(text = "Save"), point, mark = null), TAP_FLAGS)

        assertEquals(FindRequestChoice.Invalid("Give exactly one of a text, --tag, --at or --mark."), choice)
    }

    @Test
    fun `refuses a point with an index`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector.copy(index = 1), point, mark = null), TAP_FLAGS)

        val refusal = "--index picks among matching elements, so it does not go with --at."
        assertEquals(FindRequestChoice.Invalid(refusal), choice)
    }

    @Test
    fun `names every way to give a target when none is given`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector, point = null, mark = null), TAP_FLAGS)

        assertEquals(FindRequestChoice.Invalid("Give exactly one of a text, --tag, --role, --at or --mark."), choice)
    }
}
