package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.check.chooseElementTarget
import dev.cdb.cli.check.findLines
import dev.cdb.cli.check.valueLines
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.FindRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun findElements(
    request: FindRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    return when (val choice = chooseElementTarget(selector, ELEMENT_PARAMETERS)) {
        is TapTargetChoice.Chosen -> sendFind(request, choice.target, runner)
        is TapTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun sendFind(
    request: FindRequest,
    target: TapTarget,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.runIfSupported(request.app, Command.Find(target, windowOf(request.window)))
    return typedOutcomeOf<CommandResult.Matches>(outcome).toAnswer { answer ->
        val lines = if (request.valuesOnly) valueLines(answer.result.nodes) else findLines(answer.result.nodes)
        succeeded(lines.joinToString(LINE_BREAK), CommandResultCodec.encodeObject(answer.result))
    }
}
