package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.WaitRefusalText
import com.mitsinsar.cdb.cli.check.CHECK_FLAGS
import com.mitsinsar.cdb.cli.check.CheckChoice
import com.mitsinsar.cdb.cli.check.CheckFlagValues
import com.mitsinsar.cdb.cli.check.CheckNames
import com.mitsinsar.cdb.cli.check.chooseCheck
import com.mitsinsar.cdb.cli.check.givenChecks
import com.mitsinsar.cdb.cli.gesture.MARK_FLAG
import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.input.InputTargetNames
import com.mitsinsar.cdb.cli.input.numberedSelectorProblem
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.CONTAINS_FLAG
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.INDEX_FLAG
import com.mitsinsar.cdb.cli.selector.REGEX_FLAG
import com.mitsinsar.cdb.cli.selector.ROLE_FLAG
import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.cli.selector.TEXT_ARGUMENT
import com.mitsinsar.cdb.cli.selector.selectorProblem

internal data class ConditionNames(
    val selector: SelectorNames,
    val gone: String,
    val changes: String,
    val idle: String,
    val check: CheckNames,
    val mark: String,
)

internal val WAIT_FLAGS =
    ConditionNames(
        SelectorNames(TEXT_ARGUMENT, "--tag", CONTAINS_FLAG, INDEX_FLAG, ROLE_FLAG, REGEX_FLAG),
        "--gone",
        "--changes",
        "--idle",
        CHECK_FLAGS,
        MARK_FLAG,
    )

internal data class ConditionFlags(
    val selector: ElementSelector,
    val isGone: Boolean,
    val isChanges: Boolean,
    val isIdle: Boolean,
    val check: CheckFlagValues = CheckFlagValues(),
    val mark: Int? = null,
)

internal sealed interface ConditionChoice {
    data class Chosen(
        val condition: ConditionDraft,
    ) : ConditionChoice

    data class Invalid(
        val problem: String,
    ) : ConditionChoice
}

internal fun chooseCondition(
    flags: ConditionFlags,
    names: ConditionNames,
): ConditionChoice {
    val givenConditionCount =
        listOf(flags.isGone, flags.isChanges, flags.isIdle).count { isGiven -> isGiven } +
            givenChecks(flags.check).size
    if (givenConditionCount > 1) return ConditionChoice.Invalid(WaitRefusalText.oneCondition(names))
    if (flags.isIdle) return idleChoice(flags, names)
    return elementChoice(flags, names)
}

private fun idleChoice(
    flags: ConditionFlags,
    names: ConditionNames,
): ConditionChoice {
    if (!flags.selector.isEmpty() || flags.mark != null) {
        return ConditionChoice.Invalid(WaitRefusalText.idleTakesNoSelector(names))
    }
    return ConditionChoice.Chosen(ConditionDraft.Idle)
}

private fun elementChoice(
    flags: ConditionFlags,
    names: ConditionNames,
): ConditionChoice =
    when (val choice = targetDraftOf(flags, names)) {
        is TapDraftChoice.Chosen -> expectationChoice(choice.target, flags, names)
        is TapDraftChoice.Invalid -> ConditionChoice.Invalid(choice.problem)
    }

private fun targetDraftOf(
    flags: ConditionFlags,
    names: ConditionNames,
): TapDraftChoice {
    val mark = flags.mark ?: return givenTargetOf(flags, names)
    val problem = numberedSelectorProblem(flags.selector, InputTargetNames(names.selector, names.mark))
    if (problem != null) return TapDraftChoice.Invalid(problem)
    return TapDraftChoice.Chosen(TargetDraft.Numbered(mark))
}

private fun givenTargetOf(
    flags: ConditionFlags,
    names: ConditionNames,
): TapDraftChoice {
    val selector = flags.selector
    val targets = listOfNotNull(selector.textTarget(), selector.tagTarget(), selector.roleTarget())
    val target = targets.singleOrNull() ?: return TapDraftChoice.Invalid(WaitRefusalText.needsOneTarget(names))
    selectorProblem(selector, names.selector)?.let { problem -> return TapDraftChoice.Invalid(problem) }
    if (flags.isGone && selector.index != null) return TapDraftChoice.Invalid(WaitRefusalText.goneTakesNoIndex(names))
    return TapDraftChoice.Chosen(TargetDraft.Given(target))
}

private fun expectationChoice(
    target: TargetDraft,
    flags: ConditionFlags,
    names: ConditionNames,
): ConditionChoice {
    if (givenChecks(flags.check).isNotEmpty()) return holdsChoice(target, flags.check, names)
    return ConditionChoice.Chosen(ConditionDraft.OnElement(target, plainExpectation(flags)))
}

private fun holdsChoice(
    target: TargetDraft,
    check: CheckFlagValues,
    names: ConditionNames,
): ConditionChoice =
    when (val choice = chooseCheck(check, names.check)) {
        is CheckChoice.Chosen -> {
            ConditionChoice.Chosen(ConditionDraft.OnElement(target, ElementExpectation.Holds(choice.check)))
        }

        is CheckChoice.Invalid -> {
            ConditionChoice.Invalid(choice.problem)
        }
    }

private fun plainExpectation(flags: ConditionFlags): ElementExpectation {
    if (flags.isGone) return ElementExpectation.Gone
    if (flags.isChanges) return ElementExpectation.Changes
    return ElementExpectation.Appears
}
