package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.check.FindRequestChoice
import dev.cdb.cli.check.chooseFindRequest
import dev.cdb.cli.check.findLines
import dev.cdb.cli.check.matchesAt
import dev.cdb.cli.check.valueLines
import dev.cdb.cli.draftWith
import dev.cdb.cli.gesture.TapTargetInput
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.FindRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.tree.Point
import dev.cdb.cli.check.FindRequest as FindChoice

internal fun findElements(
    request: FindRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    val input = TapTargetInput(selector, request.at, request.mark)
    return when (val choice = chooseFindRequest(input, TAP_PARAMETERS)) {
        is FindRequestChoice.Chosen -> answerOf(request, matchesFor(request, choice.request, runner))
        is FindRequestChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun matchesFor(
    request: FindRequest,
    choice: FindChoice,
    runner: CommandRunner,
): TypedOutcome<CommandResult.Matches> =
    when (choice) {
        is FindChoice.Element -> matchesOf(request, choice.target, runner)
        is FindChoice.AtPoint -> matchesAtPoint(request, choice.point, runner)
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
): TypedOutcome<CommandResult.Matches> {
    val dump = Command.Dump(windowOf(request.window))
    return when (val tree = typedOutcomeOf<CommandResult.TreeResult>(runner.run(request.app, dump))) {
        is TypedOutcome.Answered -> matchesAt(tree.answer, Point(point.x, point.y), MCP_PARAMETER_NAMES.window)
        is TypedOutcome.Failed -> tree
    }
}

private fun answerOf(
    request: FindRequest,
    outcome: TypedOutcome<CommandResult.Matches>,
): ToolAnswer =
    outcome.toAnswer { answer ->
        val lines = if (request.valuesOnly) valueLines(answer.result.nodes) else findLines(answer.result.nodes)
        succeeded(lines.joinToString(LINE_BREAK), CommandResultCodec.encodeObject(answer.result))
    }
