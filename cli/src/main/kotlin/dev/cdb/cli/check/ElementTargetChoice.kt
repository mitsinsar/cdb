package dev.cdb.cli.check

import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.selector.selectorProblem

internal fun chooseElementTarget(selector: ElementSelector): TapTargetChoice {
    val targets = listOfNotNull(selector.textTarget(), selector.tagTarget(), selector.roleTarget())
    val target = targets.singleOrNull() ?: return TapTargetChoice.Invalid(SelectorText.NEEDS_ONE_SELECTOR)
    selectorProblem(selector, TAP_FLAGS.selector)?.let { problem -> return TapTargetChoice.Invalid(problem) }
    return TapTargetChoice.Chosen(target)
}
