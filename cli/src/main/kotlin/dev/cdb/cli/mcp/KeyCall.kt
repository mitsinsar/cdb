package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.input.InputTargetChoice
import dev.cdb.cli.input.chooseInputTarget
import dev.cdb.cli.input.pressedText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.KeyRequest
import dev.cdb.mcp.tools.cdb.RequestedKey
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun pressKeys(
    request: KeyRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.on, request.contains, isRegex = false, request.onTag, role = null, request.index)
    return when (val choice = chooseInputTarget(selector, ON_PARAMETERS)) {
        is InputTargetChoice.Chosen -> pressOn(request, choice.target, runner)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun pressOn(
    request: KeyRequest,
    target: TapTarget?,
    runner: CommandRunner,
): ToolAnswer {
    val key = Command.Key(request.keys.map(RequestedKey::keyPress), target, windowOf(request.window))
    return typedOutcomeOf<CommandResult.Pressed>(runner.runIfSupported(request.app, key)).toAnswer { answer ->
        val text = pressedText(answer.result, request.keys.map(RequestedKey::spec))
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}
