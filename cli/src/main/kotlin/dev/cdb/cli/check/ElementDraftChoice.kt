package dev.cdb.cli.check

import dev.cdb.cli.gesture.MARK_FLAG
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.gesture.tapDraftOf
import dev.cdb.cli.input.InputTargetNames
import dev.cdb.cli.input.numberedSelectorProblem
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector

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
