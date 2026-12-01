package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.draftWithOptional
import dev.cdb.cli.input.InputTargetInput
import dev.cdb.cli.input.pressedText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.KeyRequest
import dev.cdb.mcp.tools.cdb.RequestedKey
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun pressKeys(
    request: KeyRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.on, request.contains, request.regex, request.onTag, request.role, request.index)
    val input = InputTargetInput(selector, request.onMark)
    return sendToInputTarget(input, ON_TARGET_PARAMETERS) { target -> pressOn(request, target, runner) }
}

private fun pressOn(
    request: KeyRequest,
    target: TargetDraft?,
    runner: CommandRunner,
): ToolAnswer {
    val key =
        draftWithOptional(target) { resolved ->
            Command.Key(request.keys.map(RequestedKey::keyPress), resolved, windowOf(request.window))
        }
    return typedOutcomeOf<CommandResult.Pressed>(runner.runIfSupported(request.app, key)).toAnswer { answer ->
        val text = pressedText(answer.result, request.keys.map(RequestedKey::spec))
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}
