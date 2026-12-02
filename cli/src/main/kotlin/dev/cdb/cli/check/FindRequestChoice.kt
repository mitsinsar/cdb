package dev.cdb.cli.check

import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.gesture.TapTargetInput
import dev.cdb.cli.gesture.TapTargetNames
import dev.cdb.cli.gesture.TapTargetText
import dev.cdb.cli.gesture.chooseTapDraft
import dev.cdb.cli.input.InputTargetNames
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.protocol.request.TapTarget

internal sealed interface FindRequest {
    data class Element(
        val target: TargetDraft,
    ) : FindRequest

    data class AtPoint(
        val point: TapTarget.At,
    ) : FindRequest
}

internal sealed interface FindRequestChoice {
    data class Chosen(
        val request: FindRequest,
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
        is TapDraftChoice.Chosen -> FindRequestChoice.Chosen(requestOf(choice.target))
        is TapDraftChoice.Invalid -> FindRequestChoice.Invalid(choice.problem)
    }

private fun requestOf(target: TargetDraft): FindRequest {
    if (target is TargetDraft.Given && target.target is TapTarget.At) return FindRequest.AtPoint(target.target)
    return FindRequest.Element(target)
}
