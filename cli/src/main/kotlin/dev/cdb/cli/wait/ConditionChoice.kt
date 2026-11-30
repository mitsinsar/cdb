package dev.cdb.cli.wait

import dev.cdb.cli.WaitRefusalText
import dev.cdb.cli.selector.CONTAINS_FLAG
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.INDEX_FLAG
import dev.cdb.cli.selector.REGEX_FLAG
import dev.cdb.cli.selector.ROLE_FLAG
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.cli.selector.TEXT_ARGUMENT
import dev.cdb.cli.selector.selectorProblem
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WaitCondition

internal data class ConditionNames(
    val selector: SelectorNames,
    val gone: String,
    val changes: String,
    val idle: String,
)

internal val WAIT_FLAGS =
    ConditionNames(
        SelectorNames(TEXT_ARGUMENT, "--tag", CONTAINS_FLAG, INDEX_FLAG, ROLE_FLAG, REGEX_FLAG),
        "--gone",
        "--changes",
        "--idle",
    )

internal data class ConditionFlags(
    val selector: ElementSelector,
    val isGone: Boolean,
    val isChanges: Boolean,
    val isIdle: Boolean,
)

internal sealed interface ConditionChoice {
    data class Chosen(
        val condition: WaitCondition,
    ) : ConditionChoice

    data class Invalid(
        val problem: String,
    ) : ConditionChoice
}

internal fun chooseCondition(
    flags: ConditionFlags,
    names: ConditionNames,
): ConditionChoice {
    val givenConditionCount = listOf(flags.isGone, flags.isChanges, flags.isIdle).count { isGiven -> isGiven }
    if (givenConditionCount > 1) return ConditionChoice.Invalid(WaitRefusalText.oneCondition(names))
    if (flags.isIdle) return idleChoice(flags.selector, names)
    return elementChoice(flags, names)
}

private fun idleChoice(
    selector: ElementSelector,
    names: ConditionNames,
): ConditionChoice {
    if (!selector.isEmpty()) return ConditionChoice.Invalid(WaitRefusalText.idleTakesNoSelector(names))
    return ConditionChoice.Chosen(WaitCondition.Idle)
}

private fun elementChoice(
    flags: ConditionFlags,
    names: ConditionNames,
): ConditionChoice {
    val selector = flags.selector
    val targets = listOfNotNull(selector.textTarget(), selector.tagTarget(), selector.roleTarget())
    val target = targets.singleOrNull() ?: return ConditionChoice.Invalid(WaitRefusalText.needsOneTarget(names))
    selectorProblem(selector, names.selector)?.let { problem -> return ConditionChoice.Invalid(problem) }
    if (flags.isGone && selector.index != null) return ConditionChoice.Invalid(WaitRefusalText.goneTakesNoIndex(names))
    return ConditionChoice.Chosen(elementCondition(target, flags))
}

private fun elementCondition(
    target: TapTarget,
    flags: ConditionFlags,
): WaitCondition {
    if (flags.isGone) return WaitCondition.Gone(target)
    if (flags.isChanges) return WaitCondition.Changes(target)
    return WaitCondition.Appears(target)
}
