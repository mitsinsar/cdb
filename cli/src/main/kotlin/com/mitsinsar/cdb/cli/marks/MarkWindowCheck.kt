package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.DraftOutcome
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.elementTarget
import com.mitsinsar.cdb.cli.windowSelector
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal fun markWindowChecked(
    outcome: DraftOutcome,
    windowName: String,
): DraftOutcome {
    if (outcome !is DraftOutcome.Ready) return outcome
    val conflict = markWindowConflictOf(outcome.command, windowName) ?: return outcome
    return DraftOutcome.Refused(conflict)
}

internal fun markWindowConflict(
    mark: TapTarget.ByMark,
    window: WindowSelector?,
    windowName: String,
): CommandFailure? {
    val index = (window as? WindowSelector.ByIndex)?.index ?: return null
    if (mark.element.windowIndex == index) return null
    return CommandFailure(ExitCode.BAD_USAGE, MarkText.otherWindow(mark, index, windowName))
}

private fun markWindowConflictOf(
    command: Command,
    windowName: String,
): CommandFailure? {
    val window = command.windowSelector()
    return markTargetsOf(command).firstNotNullOfOrNull { mark -> markWindowConflict(mark, window, windowName) }
}

private fun markTargetsOf(command: Command): List<TapTarget.ByMark> =
    targetsOf(command).filterIsInstance<TapTarget.ByMark>()

private fun targetsOf(command: Command): List<TapTarget> {
    if (command is Command.Drag) return listOf(command.from, command.to)
    return listOfNotNull(command.elementTarget())
}
