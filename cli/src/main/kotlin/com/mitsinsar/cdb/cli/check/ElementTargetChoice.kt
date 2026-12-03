package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.gesture.TapTargetChoice
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.selector.selectorProblem

internal fun chooseElementTarget(
    selector: ElementSelector,
    names: SelectorNames,
): TapTargetChoice {
    val targets = listOfNotNull(selector.textTarget(), selector.tagTarget(), selector.roleTarget())
    val target = targets.singleOrNull() ?: return TapTargetChoice.Invalid(SelectorText.needsOneSelector(names))
    selectorProblem(selector, names)?.let { problem -> return TapTargetChoice.Invalid(problem) }
    return TapTargetChoice.Chosen(target)
}
