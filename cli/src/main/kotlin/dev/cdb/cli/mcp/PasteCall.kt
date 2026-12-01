package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.draftWithOptional
import dev.cdb.cli.input.InputTargetInput
import dev.cdb.cli.input.pastedText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.PasteRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun pasteText(
    request: PasteRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.into, request.contains, request.regex, request.intoTag, request.role, request.index)
    val input = InputTargetInput(selector, request.intoMark)
    return sendToInputTarget(input, INTO_TARGET_PARAMETERS) { target -> pasteInto(request, target, runner) }
}

private fun pasteInto(
    request: PasteRequest,
    target: TargetDraft?,
    runner: CommandRunner,
): ToolAnswer {
    val paste =
        draftWithOptional(target) { resolved ->
            Command.Paste(request.text, resolved, windowOf(request.window), restore = !request.noRestore)
        }
    return typedOutcomeOf<CommandResult.Pasted>(runner.runIfSupported(request.app, paste)).toAnswer { answer ->
        succeeded(pastedText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}
