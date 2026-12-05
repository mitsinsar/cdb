package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.marks.AppMarks
import com.mitsinsar.cdb.cli.marks.markWindowChecked
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command

internal data class DraftedSend(
    val setup: RunnerSetup,
    val app: PortFile,
    val draft: CommandDraft,
)

internal fun sendDrafted(
    drafted: DraftedSend,
    sendCommand: (Command) -> RunOutcome,
): RunOutcome {
    val flagNames = drafted.setup.flagNames
    val marks = AppMarks(drafted.app, { drafted.setup.marks.load(drafted.app) }, flagNames)
    return when (val outcome = markWindowChecked(drafted.draft.commandWith(marks), flagNames.window)) {
        is DraftOutcome.Ready -> sendCommand(outcome.command)
        is DraftOutcome.Refused -> RunOutcome.Failed(outcome.failure)
    }
}
