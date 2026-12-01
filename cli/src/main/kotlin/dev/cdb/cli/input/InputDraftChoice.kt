package dev.cdb.cli.input

import dev.cdb.cli.InputText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.cli.selector.SelectorText

internal data class InputTargetInput(
    val selector: ElementSelector,
    val mark: Int?,
)

internal data class InputTargetNames(
    val selector: SelectorNames,
    val mark: String,
)

internal sealed interface InputDraftChoice {
    data class Chosen(
        val target: TargetDraft?,
    ) : InputDraftChoice

    data class Invalid(
        val problem: String,
    ) : InputDraftChoice
}

internal fun chooseInputDraft(
    input: InputTargetInput,
    names: InputTargetNames,
): InputDraftChoice {
    val mark = input.mark ?: return draftChoiceOf(chooseInputTarget(input.selector, names.selector))
    if (input.selector.index != null) {
        return InputDraftChoice.Invalid(SelectorText.indexWithMark(names.selector.index, names.mark))
    }
    if (!input.selector.isEmpty()) {
        return InputDraftChoice.Invalid(
            InputText.oneTargetOrMark(names.selector, names.mark),
        )
    }
    return InputDraftChoice.Chosen(TargetDraft.Numbered(mark))
}

private fun draftChoiceOf(choice: InputTargetChoice): InputDraftChoice =
    when (choice) {
        is InputTargetChoice.Chosen -> InputDraftChoice.Chosen(choice.target?.let(TargetDraft::Given))
        is InputTargetChoice.Invalid -> InputDraftChoice.Invalid(choice.problem)
    }
