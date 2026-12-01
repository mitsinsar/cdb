package dev.cdb.cli.gesture

import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.protocol.request.TapTarget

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
    val markName = names.mark
    if (input.selector.index != null && markName != null) {
        return TapDraftChoice.Invalid(SelectorText.indexWithMark(names.selector.index, markName))
    }
    if (!input.selector.isEmpty() || input.point != null) {
        return TapDraftChoice.Invalid(TapTargetText.needsOneTarget(names))
    }
    return TapDraftChoice.Chosen(TargetDraft.Numbered(mark))
}

private fun tapDraftOf(choice: TapTargetChoice): TapDraftChoice =
    when (choice) {
        is TapTargetChoice.Chosen -> TapDraftChoice.Chosen(TargetDraft.Given(choice.target))
        is TapTargetChoice.Invalid -> TapDraftChoice.Invalid(choice.problem)
    }
