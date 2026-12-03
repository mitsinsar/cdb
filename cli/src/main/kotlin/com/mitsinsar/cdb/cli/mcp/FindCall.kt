package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.check.FindKind
import com.mitsinsar.cdb.cli.check.FindRequestChoice
import com.mitsinsar.cdb.cli.check.chooseFindRequest
import com.mitsinsar.cdb.cli.check.findLines
import com.mitsinsar.cdb.cli.check.matchesAt
import com.mitsinsar.cdb.cli.check.partialTreeNoteOf
import com.mitsinsar.cdb.cli.check.valueLines
import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.gesture.TapTargetInput
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.FindRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.tree.Point

internal fun findElements(
    request: FindRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    val input = TapTargetInput(selector, request.at, request.mark)
    return when (val choice = chooseFindRequest(input, TAP_PARAMETERS)) {
        is FindRequestChoice.Chosen -> answerOf(request, matchesFor(request, choice.kind, runner))
        is FindRequestChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private data class FoundMatches(
    val outcome: TypedOutcome<CommandResult.Matches>,
    val warnings: List<String> = emptyList(),
)

private fun matchesFor(
    request: FindRequest,
    kind: FindKind,
    runner: CommandRunner,
): FoundMatches =
    when (kind) {
        is FindKind.Element -> FoundMatches(matchesOf(request, kind.target, runner))
        is FindKind.AtPoint -> matchesAtPoint(request, kind.point, runner)
    }

private fun matchesOf(
    request: FindRequest,
    target: TargetDraft,
    runner: CommandRunner,
): TypedOutcome<CommandResult.Matches> {
    val draft = draftWith(target) { resolved -> Command.Find(resolved, windowOf(request.window)) }
    return typedOutcomeOf(runner.runIfSupported(request.app, draft))
}

private fun matchesAtPoint(
    request: FindRequest,
    point: TapTarget.At,
    runner: CommandRunner,
): FoundMatches {
    val dump = Command.Dump(windowOf(request.window))
    return when (val tree = typedOutcomeOf<CommandResult.TreeResult>(runner.run(request.app, dump))) {
        is TypedOutcome.Answered -> matchesInTree(tree.answer, point)
        is TypedOutcome.Failed -> FoundMatches(tree)
    }
}

private fun matchesInTree(
    tree: AppAnswer<CommandResult.TreeResult>,
    point: TapTarget.At,
): FoundMatches {
    val outcome = matchesAt(tree, Point(point.x, point.y), MCP_PARAMETER_NAMES.window)
    return FoundMatches(outcome, listOfNotNull(partialTreeNoteOf(tree.result)))
}

private fun answerOf(
    request: FindRequest,
    found: FoundMatches,
): ToolAnswer =
    found.outcome.toAnswer { answer ->
        val lines = if (request.valuesOnly) valueLines(answer.result.nodes) else findLines(answer.result.nodes)
        succeeded(lines.joinToString(LINE_BREAK), CommandResultCodec.encodeObject(answer.result), found.warnings)
    }
