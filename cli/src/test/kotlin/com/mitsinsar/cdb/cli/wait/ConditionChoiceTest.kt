package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.WaitRefusalText
import com.mitsinsar.cdb.cli.check.CheckFlagValues
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val noSelection =
    ElementSelector(text = null, isSubstringMatch = false, isRegex = false, tag = null, role = null, index = null)

class ConditionChoiceTest {
    @Test
    fun `chooses a change of the indexed contained text`() {
        val selector = noSelection.copy(text = "Count", isSubstringMatch = true, index = 1)

        val choice =
            choose(ConditionFlags(selector, isGone = false, isChanges = true, isIdle = false))

        val target = TapTarget.ByText("Count", TextMatch.CONTAINS, index = 1)
        assertEquals(ConditionChoice.Chosen(onElement(target, ElementExpectation.Changes)), choice)
    }

    @Test
    fun `chooses idle when idle is given alone`() {
        val choice =
            choose(ConditionFlags(noSelection, isGone = false, isChanges = false, isIdle = true))

        assertEquals(ConditionChoice.Chosen(ConditionDraft.Idle), choice)
    }

    @Test
    fun `refuses contains with a tag`() {
        val selector = noSelection.copy(tag = "spinner", isSubstringMatch = true)

        val choice =
            choose(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = false))

        assertEquals(ConditionChoice.Invalid(SelectorText.containsNeedsText(WAIT_FLAGS.selector)), choice)
    }

    @Test
    fun `refuses a text and a tag together`() {
        val selector = noSelection.copy(text = "Saved", tag = "status")

        val choice =
            choose(ConditionFlags(selector, isGone = true, isChanges = false, isIdle = false))

        assertEquals(ConditionChoice.Invalid(WaitRefusalText.needsOneTarget(WAIT_FLAGS)), choice)
    }

    @Test
    fun `refuses an index with idle`() {
        val selector = noSelection.copy(index = 0)

        val choice =
            choose(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = true))

        assertEquals(ConditionChoice.Invalid(WaitRefusalText.idleTakesNoSelector(WAIT_FLAGS)), choice)
    }

    @Test
    fun `refuses an index with gone`() {
        val selector = noSelection.copy(text = "Saved", index = 1)

        val choice =
            choose(ConditionFlags(selector, isGone = true, isChanges = false, isIdle = false))

        assertEquals(ConditionChoice.Invalid(WaitRefusalText.goneTakesNoIndex(WAIT_FLAGS)), choice)
    }

    @Test
    fun `chooses a state check as a holds condition`() {
        val selector = noSelection.copy(text = "Save")
        val check = CheckFlagValues(isDisabled = true)

        val choice = choose(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = false, check))

        val target = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
        val holds = onElement(target, ElementExpectation.Holds(ElementCheck.HasState(NodeState.ENABLED, false)))
        assertEquals(ConditionChoice.Chosen(holds), choice)
    }

    @Test
    fun `chooses a value check on the indexed element as a holds condition`() {
        val selector = noSelection.copy(tag = "volume", index = 1)
        val check = CheckFlagValues(valueContains = "5")

        val choice = choose(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = false, check))

        val expectation = ElementExpectation.Holds(ElementCheck.HasValue("5", TextMatch.CONTAINS))
        val holds = onElement(TapTarget.ByTag("volume", 1), expectation)
        assertEquals(ConditionChoice.Chosen(holds), choice)
    }

    @Test
    fun `refuses a check together with gone`() {
        val selector = noSelection.copy(text = "Save")
        val check = CheckFlagValues(isEnabled = true)

        val choice = choose(ConditionFlags(selector, isGone = true, isChanges = false, isIdle = false, check))

        assertEquals(ConditionChoice.Invalid(WaitRefusalText.oneCondition(WAIT_FLAGS)), choice)
    }

    @Test
    fun `refuses a check together with changes`() {
        val selector = noSelection.copy(text = "Save")
        val check = CheckFlagValues(isEnabled = true)

        val choice = choose(ConditionFlags(selector, isGone = false, isChanges = true, isIdle = false, check))

        assertEquals(ConditionChoice.Invalid(WaitRefusalText.oneCondition(WAIT_FLAGS)), choice)
    }

    @Test
    fun `refuses a check together with idle`() {
        val check = CheckFlagValues(isEnabled = true)

        val choice = choose(ConditionFlags(noSelection, isGone = false, isChanges = false, isIdle = true, check))

        assertEquals(ConditionChoice.Invalid(WaitRefusalText.oneCondition(WAIT_FLAGS)), choice)
    }

    @Test
    fun `refuses two checks`() {
        val selector = noSelection.copy(text = "Save")
        val check = CheckFlagValues(isEnabled = true, isFocused = true)

        val choice = choose(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = false, check))

        assertEquals(ConditionChoice.Invalid(WaitRefusalText.oneCondition(WAIT_FLAGS)), choice)
    }

    @Test
    fun `refuses a value pattern that does not compile`() {
        val selector = noSelection.copy(text = "Save")
        val check = CheckFlagValues(valueRegex = "(")

        val choice = choose(ConditionFlags(selector, isGone = false, isChanges = false, isIdle = false, check))

        val problem = (choice as ConditionChoice.Invalid).problem
        assertTrue(problem.startsWith("--value-regex needs a valid pattern"), problem)
    }

    @Test
    fun `lists the check flags in the one-condition refusal`() {
        val expected =
            "Give at most one of --gone, --changes, --idle, --value, --value-contains, --value-regex, " +
                "--enabled, --disabled, --focused, --checked, --unchecked and --selected."

        assertEquals(expected, WaitRefusalText.oneCondition(WAIT_FLAGS))
    }

    private fun choose(flags: ConditionFlags): ConditionChoice = chooseCondition(flags, WAIT_FLAGS)

    private fun onElement(
        target: TapTarget,
        expectation: ElementExpectation,
    ): ConditionDraft = ConditionDraft.OnElement(TargetDraft.Given(target), expectation)
}
