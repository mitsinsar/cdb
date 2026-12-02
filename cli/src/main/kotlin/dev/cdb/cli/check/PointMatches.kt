package dev.cdb.cli.check

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.FindText
import dev.cdb.cli.MissText
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.labelOf
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.Point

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
