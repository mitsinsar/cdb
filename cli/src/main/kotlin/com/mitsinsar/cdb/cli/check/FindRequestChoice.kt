package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.gesture.TapTargetInput
import com.mitsinsar.cdb.cli.gesture.TapTargetNames
import com.mitsinsar.cdb.cli.gesture.TapTargetText
import com.mitsinsar.cdb.cli.gesture.chooseTapDraft
import com.mitsinsar.cdb.cli.input.InputTargetNames
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.TapTarget

internal sealed interface FindKind {
    data class Element(
        val target: TargetDraft,
    ) : FindKind

    data class AtPoint(
        val point: TapTarget.At,
    ) : FindKind
}

internal sealed interface FindRequestChoice {
    data class Chosen(
        val kind: FindKind,
    ) : FindRequestChoice

    data class Invalid(
        val problem: String,
    ) : FindRequestChoice
}

internal fun chooseFindRequest(
    input: TapTargetInput,
    names: TapTargetNames,
): FindRequestChoice {
    if (!hasAnyTarget(input)) return FindRequestChoice.Invalid(TapTargetText.needsOneTargetOrRole(names))
    if (input.point != null) return requestChoiceOf(chooseTapDraft(input, names))
    val elementNames = InputTargetNames(names.selector, names.mark)
    return requestChoiceOf(chooseElementDraft(input.selector, input.mark, elementNames))
}

private fun hasAnyTarget(input: TapTargetInput): Boolean {
    val selector = input.selector
    return listOfNotNull(selector.text, selector.tag, selector.role, input.point, input.mark).isNotEmpty()
}

private fun requestChoiceOf(choice: TapDraftChoice): FindRequestChoice =
    when (choice) {
        is TapDraftChoice.Chosen -> FindRequestChoice.Chosen(kindOf(choice.target))
        is TapDraftChoice.Invalid -> FindRequestChoice.Invalid(choice.problem)
    }

private fun kindOf(target: TargetDraft): FindKind {
    if (target is TargetDraft.Given && target.target is TapTarget.At) return FindKind.AtPoint(target.target)
    return FindKind.Element(target)
}
