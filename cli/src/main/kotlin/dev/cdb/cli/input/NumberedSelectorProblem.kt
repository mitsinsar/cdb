package dev.cdb.cli.input

import dev.cdb.cli.InputText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText

internal fun numberedSelectorProblem(
    selector: ElementSelector,
    names: InputTargetNames,
): String? {
    if (selector.index != null) return SelectorText.indexWithMark(names.selector.index, names.mark)
    if (!selector.isEmpty()) return InputText.oneTargetOrMark(names.selector, names.mark)
    return null
}
