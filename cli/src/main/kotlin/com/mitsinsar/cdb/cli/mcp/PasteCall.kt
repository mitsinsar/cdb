package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.pastedText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.PasteRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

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
