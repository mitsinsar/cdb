package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorNames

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
    numberedSelectorProblem(input.selector, names)?.let { problem -> return InputDraftChoice.Invalid(problem) }
    return InputDraftChoice.Chosen(TargetDraft.Numbered(mark))
}

private fun draftChoiceOf(choice: InputTargetChoice): InputDraftChoice =
    when (choice) {
        is InputTargetChoice.Chosen -> InputDraftChoice.Chosen(choice.target?.let(TargetDraft::Given))
        is InputTargetChoice.Invalid -> InputDraftChoice.Invalid(choice.problem)
    }
