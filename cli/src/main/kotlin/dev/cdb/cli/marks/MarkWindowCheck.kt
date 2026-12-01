package dev.cdb.cli.marks

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.DraftOutcome
import dev.cdb.cli.ExitCode
import dev.cdb.cli.elementTarget
import dev.cdb.cli.windowSelector
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector

internal fun markWindowChecked(
    outcome: DraftOutcome,
    windowName: String,
): DraftOutcome {
    if (outcome !is DraftOutcome.Ready) return outcome
    val conflict = markWindowConflictOf(outcome.command, windowName) ?: return outcome
    return DraftOutcome.Refused(conflict)
}

private fun markWindowConflictOf(
    command: Command,
    windowName: String,
): CommandFailure? {
    val window = command.windowSelector() as? WindowSelector.ByIndex ?: return null
    val mark = markTargetsOf(command).firstOrNull { mark -> mark.element.windowIndex != window.index } ?: return null
    return CommandFailure(ExitCode.BAD_USAGE, MarkText.otherWindow(mark, window.index, windowName))
}

private fun markTargetsOf(command: Command): List<TapTarget.ByMark> {
    val targets =
        if (command is Command.Drag) {
            listOf(
                command.from,
                command.to,
            )
        } else {
            listOfNotNull(command.elementTarget())
        }
    return targets.filterIsInstance<TapTarget.ByMark>()
}
