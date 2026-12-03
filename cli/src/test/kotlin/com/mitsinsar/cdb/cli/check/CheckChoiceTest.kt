package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CheckChoiceTest {
    private val noFlags = CheckFlagValues()

    @Test
    fun `chooses exists when no check flag is given`() {
        assertEquals(CheckChoice.Chosen(ElementCheck.Exists), choose(noFlags))
    }

    @Test
    fun `chooses gone`() {
        assertEquals(CheckChoice.Chosen(ElementCheck.Gone), choose(noFlags.copy(isGone = true)))
    }

    @Test
    fun `chooses an exact value`() {
        val choice = choose(noFlags.copy(value = "50"))

        assertEquals(CheckChoice.Chosen(ElementCheck.HasValue("50", TextMatch.EXACT)), choice)
    }

    @Test
    fun `chooses a contained value`() {
        val choice = choose(noFlags.copy(valueContains = "5"))

        assertEquals(CheckChoice.Chosen(ElementCheck.HasValue("5", TextMatch.CONTAINS)), choice)
    }

    @Test
    fun `chooses a value pattern`() {
        val choice = choose(noFlags.copy(valueRegex = "^5"))

        assertEquals(CheckChoice.Chosen(ElementCheck.HasValue("^5", TextMatch.REGEX)), choice)
    }

    @Test
    fun `chooses each state flag with its expectation`() {
        val expected =
            mapOf(
                noFlags.copy(isEnabled = true) to ElementCheck.HasState(NodeState.ENABLED, true),
                noFlags.copy(isDisabled = true) to ElementCheck.HasState(NodeState.ENABLED, false),
                noFlags.copy(isFocused = true) to ElementCheck.HasState(NodeState.FOCUSED, true),
                noFlags.copy(isChecked = true) to ElementCheck.HasState(NodeState.CHECKED, true),
                noFlags.copy(isUnchecked = true) to ElementCheck.HasState(NodeState.CHECKED, false),
                noFlags.copy(isSelected = true) to ElementCheck.HasState(NodeState.SELECTED, true),
            )

        expected.forEach { (flags, check) -> assertEquals(CheckChoice.Chosen(check), choose(flags)) }
    }

    @Test
    fun `refuses two check flags`() {
        val choice = choose(noFlags.copy(isEnabled = true, value = "50"))

        assertEquals(CheckChoice.Invalid(CheckRefusalText.oneCheck(CHECK_FLAGS)), choice)
    }

    @Test
    fun `refuses gone with a state flag`() {
        val choice = choose(noFlags.copy(isGone = true, isChecked = true))

        assertEquals(CheckChoice.Invalid(CheckRefusalText.oneCheck(CHECK_FLAGS)), choice)
    }

    @Test
    fun `refuses a value pattern that does not compile`() {
        val choice = choose(noFlags.copy(valueRegex = "(")) as CheckChoice.Invalid

        assertTrue(choice.problem.startsWith("--value-regex needs a valid pattern, but the "), choice.problem)
    }

    @Test
    fun `lists every check flag in the one-check refusal`() {
        val expected =
            "Give at most one of --value, --value-contains, --value-regex, --enabled, --disabled, " +
                "--focused, --checked, --unchecked, --selected and --gone."

        assertEquals(expected, CheckRefusalText.oneCheck(CHECK_FLAGS))
    }

    private fun choose(flags: CheckFlagValues): CheckChoice = chooseCheck(flags, CHECK_FLAGS)
}
