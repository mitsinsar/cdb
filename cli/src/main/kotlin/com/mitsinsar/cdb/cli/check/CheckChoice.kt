package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.patternProblem
import com.mitsinsar.cdb.protocol.tree.NodeState

internal data class CheckFlagValues(
    val value: String? = null,
    val valueContains: String? = null,
    val valueRegex: String? = null,
    val isEnabled: Boolean = false,
    val isDisabled: Boolean = false,
    val isFocused: Boolean = false,
    val isChecked: Boolean = false,
    val isUnchecked: Boolean = false,
    val isSelected: Boolean = false,
    val isGone: Boolean = false,
)

internal sealed interface CheckChoice {
    data class Chosen(
        val check: ElementCheck,
    ) : CheckChoice

    data class Invalid(
        val problem: String,
    ) : CheckChoice
}

internal fun chooseCheck(
    flags: CheckFlagValues,
    names: CheckNames,
): CheckChoice {
    val givenChecks = givenChecks(flags)
    if (givenChecks.size > 1) return CheckChoice.Invalid(CheckRefusalText.oneCheck(names))
    val check = givenChecks.singleOrNull() ?: return CheckChoice.Chosen(ElementCheck.Exists)
    val problem = patternProblemOf(check) ?: return CheckChoice.Chosen(check)
    return CheckChoice.Invalid(CheckRefusalText.invalidPattern(names, problem))
}

internal fun givenChecks(flags: CheckFlagValues): List<ElementCheck> =
    listOfNotNull(
        flags.value?.let { text -> ElementCheck.HasValue(text, TextMatch.EXACT) },
        flags.valueContains?.let { text -> ElementCheck.HasValue(text, TextMatch.CONTAINS) },
        flags.valueRegex?.let { pattern -> ElementCheck.HasValue(pattern, TextMatch.REGEX) },
        stateCheck(flags.isEnabled, NodeState.ENABLED, isExpected = true),
        stateCheck(flags.isDisabled, NodeState.ENABLED, isExpected = false),
        stateCheck(flags.isFocused, NodeState.FOCUSED, isExpected = true),
        stateCheck(flags.isChecked, NodeState.CHECKED, isExpected = true),
        stateCheck(flags.isUnchecked, NodeState.CHECKED, isExpected = false),
        stateCheck(flags.isSelected, NodeState.SELECTED, isExpected = true),
        ElementCheck.Gone.takeIf { flags.isGone },
    )

private fun stateCheck(
    isGiven: Boolean,
    state: NodeState,
    isExpected: Boolean,
): ElementCheck? = ElementCheck.HasState(state, isExpected).takeIf { isGiven }

private fun patternProblemOf(check: ElementCheck): String? {
    if (check !is ElementCheck.HasValue || check.match != TextMatch.REGEX) return null
    return patternProblem(check.text)
}
