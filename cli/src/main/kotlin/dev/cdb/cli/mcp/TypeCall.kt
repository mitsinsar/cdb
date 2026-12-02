package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.draftWithOptional
import dev.cdb.cli.input.InputTargetInput
import dev.cdb.cli.input.typeResultText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.TypeRequest
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun typeText(
    request: TypeRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.into, request.contains, request.regex, request.intoTag, request.role, request.index)
    val input = InputTargetInput(selector, request.intoMark)
    return sendToInputTarget(input, INTO_TARGET_PARAMETERS) { target -> typeInto(request, target, runner) }
}

private fun typeInto(
    request: TypeRequest,
    target: TargetDraft?,
    runner: CommandRunner,
): ToolAnswer {
    val type =
        draftWithOptional(target) { resolved ->
            Command.Type(request.text, resolved, windowOf(request.window), request.clear)
        }
    return typedOutcomeOf<CommandResult.Typed>(runner.runIfSupported(request.app, type)).toAnswer { answer ->
        succeeded(typeResultText(request.text, answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}
