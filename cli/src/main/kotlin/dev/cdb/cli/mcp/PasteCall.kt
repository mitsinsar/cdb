package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.input.InputTargetChoice
import dev.cdb.cli.input.chooseInputTarget
import dev.cdb.cli.input.pastedText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.PasteRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun pasteText(
    request: PasteRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.into, request.contains, request.regex, request.intoTag, request.role, request.index)
    return when (val choice = chooseInputTarget(selector, INTO_PARAMETERS)) {
        is InputTargetChoice.Chosen -> pasteInto(request, choice.target, runner)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun pasteInto(
    request: PasteRequest,
    target: TapTarget?,
    runner: CommandRunner,
): ToolAnswer {
    val paste = Command.Paste(request.text, target, windowOf(request.window), restore = !request.noRestore)
    return typedOutcomeOf<CommandResult.Pasted>(runner.runIfSupported(request.app, paste)).toAnswer { answer ->
        succeeded(pastedText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}
