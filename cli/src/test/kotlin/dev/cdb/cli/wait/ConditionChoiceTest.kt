package dev.cdb.cli.wait

import dev.cdb.cli.WaitText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.request.WaitCondition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val noSelection = ElementSelector(text = null, isSubstringMatch = false, tag = null, index = null)

class ConditionChoiceTest {
    @Test
    fun `chooses a change of the indexed contained text`() {
        val selector = noSelection.copy(text = "Count", isSubstringMatch = true, index = 1)

        val choice = chooseCondition(ConditionFlags(selector, isGone = false, isChanges = true, isIdle = false))

        val target = TapTarget.ByText("Count", TextMatch.CONTAINS, index = 1)
        assertEquals(ConditionChoice.Chosen(WaitCondition.Changes(target)), choice)
    }

    @Test
    fun `chooses idle when idle is given alone`() {
        val choice = chooseCondition(ConditionFlags(noSelection, isGone = false, isChanges = false, isIdle = true))

        assertEquals(ConditionChoice.Chosen(WaitCondition.Idle), choice)
    }

    @Test
    fun `refuses contains with a tag`() {
        val selector = noSelection.copy(tag = "spinner", isSubstringMatch = true)

        val choice = chooseCondition(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = false))

        assertEquals(ConditionChoice.Invalid(SelectorText.containsNeedsText(WAIT_SELECTOR_FLAGS)), choice)
    }

    @Test
    fun `refuses a text and a tag together`() {
        val selector = noSelection.copy(text = "Saved", tag = "status")

        val choice = chooseCondition(ConditionFlags(selector, isGone = true, isChanges = false, isIdle = false))

        assertEquals(ConditionChoice.Invalid(WaitText.NEEDS_ONE_TARGET), choice)
    }

    @Test
    fun `refuses an index with idle`() {
        val selector = noSelection.copy(index = 0)

        val choice = chooseCondition(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = true))

        assertEquals(ConditionChoice.Invalid(WaitText.IDLE_TAKES_NO_SELECTOR), choice)
    }

    @Test
    fun `refuses an index with gone`() {
        val selector = noSelection.copy(text = "Saved", index = 1)

        val choice = chooseCondition(ConditionFlags(selector, isGone = true, isChanges = false, isIdle = false))

        assertEquals(ConditionChoice.Invalid(WaitText.GONE_TAKES_NO_INDEX), choice)
    }
}
