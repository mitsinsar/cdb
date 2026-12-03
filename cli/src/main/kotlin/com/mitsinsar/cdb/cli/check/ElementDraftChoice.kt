package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.gesture.MARK_FLAG
import com.mitsinsar.cdb.cli.gesture.TAP_FLAGS
import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.gesture.tapDraftOf
import com.mitsinsar.cdb.cli.input.InputTargetNames
import com.mitsinsar.cdb.cli.input.numberedSelectorProblem
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector

internal val ELEMENT_FLAGS = InputTargetNames(TAP_FLAGS.selector, MARK_FLAG)

internal fun chooseElementDraft(
    selector: ElementSelector,
    mark: Int?,
    names: InputTargetNames,
): TapDraftChoice {
    if (mark == null) return tapDraftOf(chooseElementTarget(selector, names.selector))
    numberedSelectorProblem(selector, names)?.let { problem -> return TapDraftChoice.Invalid(problem) }
    return TapDraftChoice.Chosen(TargetDraft.Numbered(mark))
}

internal fun isElementGiven(
    selector: ElementSelector,
    mark: Int?,
): Boolean = !selector.isEmpty() || mark != null
