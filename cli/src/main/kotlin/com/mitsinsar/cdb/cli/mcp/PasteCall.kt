package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.pastedText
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
    val requested = RequestedWait(INTO_WAIT_PARAMETERS, request.waitMs)
    return sendToWaitedTarget(input, requested) { target -> pasteInto(request, target, runner) }
}

private fun pasteInto(
    request: PasteRequest,
    target: WaitedTarget,
    runner: CommandRunner,
): ToolAnswer {
    val paste =
        draftWithOptional(target.draft) { resolved ->
            Command.Paste(
                request.text,
                resolved,
                windowOf(request.window),
                !request.noRestore,
                target.waitMs,
                !request.noScroll,
            )
        }
    return typedOutcomeOf<CommandResult.Pasted>(runner.runIfSupported(request.app, paste)).toAnswer { answer ->
        succeeded(pastedText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}
