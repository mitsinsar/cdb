package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.check.FindKind
import dev.cdb.cli.check.FindRequestChoice
import dev.cdb.cli.check.chooseFindRequest
import dev.cdb.cli.check.findLines
import dev.cdb.cli.check.matchesAt
import dev.cdb.cli.check.partialTreeNoteOf
import dev.cdb.cli.check.valueLines
import dev.cdb.cli.draftWith
import dev.cdb.cli.gesture.TapTargetInput
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.text.LINE_BREAK
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.FindRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.tree.Point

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
