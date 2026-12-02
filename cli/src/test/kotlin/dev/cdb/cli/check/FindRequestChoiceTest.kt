package dev.cdb.cli.check

import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapTargetInput
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.protocol.request.TapTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FindRequestChoiceTest {
    private val noSelector = ElementSelector(null, false, false, null, null, null)
    private val point = TapTarget.At(50.0, 20.0)

    @Test
    fun `chooses a point alone`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector, point, mark = null), TAP_FLAGS)

        assertEquals(FindRequestChoice.Chosen(FindRequest.AtPoint(point)), choice)
    }

    @Test
    fun `refuses a point with a text`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector.copy(text = "Save"), point, mark = null), TAP_FLAGS)

        assertTrue(choice is FindRequestChoice.Invalid, "Choice: $choice")
    }

    @Test
    fun `refuses a point with an index`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector.copy(index = 1), point, mark = null), TAP_FLAGS)

        assertTrue(choice is FindRequestChoice.Invalid, "Choice: $choice")
    }

    @Test
    fun `names every way to give a target when none is given`() {
        val choice = chooseFindRequest(TapTargetInput(noSelector, point = null, mark = null), TAP_FLAGS)

        assertEquals(FindRequestChoice.Invalid("Give exactly one of a text, --tag, --role, --at or --mark."), choice)
    }
}
