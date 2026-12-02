package dev.cdb.cli.check

import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.gesture.TapTargetInput
import dev.cdb.cli.gesture.TapTargetNames
import dev.cdb.cli.gesture.chooseTapDraft
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.protocol.request.TapTarget

internal val FIND_FLAGS = TapTargetNames(TAP_FLAGS.selector, TAP_FLAGS.at)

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
    if (input.point == null) return elementRequestOf(chooseElementTarget(input.selector, names.selector))
    return pointRequestOf(chooseTapDraft(input, names))
}

private fun elementRequestOf(choice: TapTargetChoice): FindRequestChoice =
    when (choice) {
        is TapTargetChoice.Chosen -> FindRequestChoice.Chosen(FindRequest.Element(TargetDraft.Given(choice.target)))
        is TapTargetChoice.Invalid -> FindRequestChoice.Invalid(choice.problem)
    }

private fun pointRequestOf(choice: TapDraftChoice): FindRequestChoice =
    when (choice) {
        is TapDraftChoice.Chosen -> FindRequestChoice.Chosen(requestOf(choice.target))
        is TapDraftChoice.Invalid -> FindRequestChoice.Invalid(choice.problem)
    }

private fun requestOf(target: TargetDraft): FindRequest {
    if (target is TargetDraft.Given && target.target is TapTarget.At) return FindRequest.AtPoint(target.target)
    return FindRequest.Element(target)
}
