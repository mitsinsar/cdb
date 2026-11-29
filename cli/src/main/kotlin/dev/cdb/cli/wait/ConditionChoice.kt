package dev.cdb.cli.wait

import dev.cdb.cli.WaitText
import dev.cdb.cli.selector.CONTAINS_FLAG
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.INDEX_FLAG
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.cli.selector.SelectorText
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WaitCondition

internal val WAIT_SELECTOR_FLAGS = SelectorNames("a text", "--tag", CONTAINS_FLAG, INDEX_FLAG)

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

internal fun chooseCondition(flags: ConditionFlags): ConditionChoice {
    val givenConditionCount = listOf(flags.isGone, flags.isChanges, flags.isIdle).count { isGiven -> isGiven }
    if (givenConditionCount > 1) return ConditionChoice.Invalid(WaitText.ONE_CONDITION)
    if (flags.isIdle) return idleChoice(flags.selector)
    return elementChoice(flags)
}

private fun idleChoice(selector: ElementSelector): ConditionChoice {
    if (!selector.isEmpty()) return ConditionChoice.Invalid(WaitText.IDLE_TAKES_NO_SELECTOR)
    return ConditionChoice.Chosen(WaitCondition.Idle)
}

private fun elementChoice(flags: ConditionFlags): ConditionChoice {
    val selector = flags.selector
    val targets = listOfNotNull(selector.textTarget(), selector.tagTarget())
    val target = targets.singleOrNull() ?: return ConditionChoice.Invalid(WaitText.NEEDS_ONE_TARGET)
    if (selector.isSubstringMatch && target !is TapTarget.ByText) {
        return ConditionChoice.Invalid(SelectorText.containsNeedsText(WAIT_SELECTOR_FLAGS))
    }
    if (flags.isGone && selector.index != null) return ConditionChoice.Invalid(WaitText.GONE_TAKES_NO_INDEX)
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
