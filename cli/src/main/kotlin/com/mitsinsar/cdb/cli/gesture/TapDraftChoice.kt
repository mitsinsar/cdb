package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.protocol.request.TapTarget

internal data class TapTargetInput(
    val selector: ElementSelector,
    val point: TapTarget.At?,
    val mark: Int?,
)

internal sealed interface TapDraftChoice {
    data class Chosen(
        val target: TargetDraft,
    ) : TapDraftChoice

    data class Invalid(
        val problem: String,
    ) : TapDraftChoice
}

internal fun chooseTapDraft(
    input: TapTargetInput,
    names: TapTargetNames,
): TapDraftChoice {
    val mark = input.mark ?: return tapDraftOf(chooseTapTarget(input.selector, input.point, names))
    if (input.selector.index != null) {
        return TapDraftChoice.Invalid(SelectorText.indexWithMark(names.selector.index, names.mark))
    }
    if (!input.selector.isEmpty() || input.point != null) {
        return TapDraftChoice.Invalid(TapTargetText.needsOneTarget(names))
    }
    return TapDraftChoice.Chosen(TargetDraft.Numbered(mark))
}

internal fun tapDraftOf(choice: TapTargetChoice): TapDraftChoice =
    when (choice) {
        is TapTargetChoice.Chosen -> TapDraftChoice.Chosen(TargetDraft.Given(choice.target))
        is TapTargetChoice.Invalid -> TapDraftChoice.Invalid(choice.problem)
    }
