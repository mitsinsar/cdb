package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.input.InputTargetChoice
import dev.cdb.cli.input.chooseInputTarget
import dev.cdb.cli.input.typedText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.TypeRequest
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun typeText(
    request: TypeRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.into, request.contains, isRegex = false, request.intoTag, role = null, request.index)
    return when (val choice = chooseInputTarget(selector, INTO_PARAMETERS)) {
        is InputTargetChoice.Chosen -> typeInto(request, choice.target, runner)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun typeInto(
    request: TypeRequest,
    target: TapTarget?,
    runner: CommandRunner,
): ToolAnswer {
    val type = Command.Type(request.text, target, windowOf(request.window), request.clear)
    return typedOutcomeOf<CommandResult.Typed>(runner.runIfSupported(request.app, type)).toAnswer { answer ->
        succeeded(typedText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}
