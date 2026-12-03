package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.marks.AppMarks
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.marks.TargetResolution
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget

internal sealed interface DraftOutcome {
    data class Ready(
        val command: Command,
    ) : DraftOutcome

    data class Refused(
        val failure: CommandFailure,
    ) : DraftOutcome
}

internal fun interface CommandDraft {
    fun commandWith(marks: AppMarks): DraftOutcome
}

internal fun readyDraft(command: Command): CommandDraft = CommandDraft { DraftOutcome.Ready(command) }

internal fun draftWith(
    target: TargetDraft,
    build: (TapTarget) -> Command,
): CommandDraft =
    CommandDraft { marks ->
        marks.resolve(target).then { resolved -> DraftOutcome.Ready(build(resolved)) }
    }

internal fun draftWithOptional(
    target: TargetDraft?,
    build: (TapTarget?) -> Command,
): CommandDraft {
    if (target == null) return readyDraft(build(null))
    return draftWith(target, build)
}

internal fun draftWithBoth(
    first: TargetDraft,
    second: TargetDraft,
    build: (TapTarget, TapTarget) -> Command,
): CommandDraft =
    CommandDraft { marks ->
        marks.resolve(first).then { firstTarget ->
            marks.resolve(second).then { secondTarget -> DraftOutcome.Ready(build(firstTarget, secondTarget)) }
        }
    }

private fun TargetResolution.then(next: (TapTarget) -> DraftOutcome): DraftOutcome =
    when (this) {
        is TargetResolution.Resolved -> next(target)
        is TargetResolution.Refused -> DraftOutcome.Refused(failure)
    }
