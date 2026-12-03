package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText

internal fun numberedSelectorProblem(
    selector: ElementSelector,
    names: InputTargetNames,
): String? {
    if (selector.index != null) return SelectorText.indexWithMark(names.selector.index, names.mark)
    if (!selector.isEmpty()) return InputText.oneTargetOrMark(names.selector, names.mark)
    return null
}
