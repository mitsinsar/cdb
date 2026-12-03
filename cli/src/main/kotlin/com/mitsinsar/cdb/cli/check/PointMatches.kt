package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.FindText
import com.mitsinsar.cdb.cli.MissText
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Point

internal fun matchesAt(
    answer: AppAnswer<CommandResult.TreeResult>,
    point: Point,
    windowFlag: String,
): TypedOutcome<CommandResult.Matches> {
    val search = PointSearch(labelOf(answer.app), point)
    val windows = answer.result.windows
    if (windows.isEmpty()) return failed(ExitCode.CHECK_FAILED, MissText.noWindowShowing(search.appLabel))
    if (windows.size > 1) return failed(ExitCode.BAD_USAGE, FindText.severalWindowsAt(search, windows, windowFlag))
    val window = windows.single()
    val nodes = nodesAt(window, point)
    if (nodes.isEmpty()) return failed(ExitCode.CHECK_FAILED, FindText.nothingAt(search, window))
    return TypedOutcome.Answered(AppAnswer(answer.app, CommandResult.Matches(nodes)))
}

internal fun partialTreeNoteOf(tree: CommandResult.TreeResult): String? =
    CliText.PARTIAL_TREE.takeUnless { tree.isComplete }

private fun failed(
    exitCode: ExitCode,
    message: String,
): TypedOutcome<Nothing> = TypedOutcome.Failed(CommandFailure(exitCode, message))
