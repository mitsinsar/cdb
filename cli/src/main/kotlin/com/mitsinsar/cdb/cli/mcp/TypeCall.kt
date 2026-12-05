package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.typeResultText
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.TypeRequest
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal fun typeText(
    request: TypeRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.into, request.contains, request.regex, request.intoTag, request.role, request.index)
    val input = InputTargetInput(selector, request.intoMark)
    val requested = RequestedWait(INTO_WAIT_PARAMETERS, request.waitMs)
    return sendToWaitedTarget(input, requested) { target -> typeInto(request, target, runner) }
}

private fun typeInto(
    request: TypeRequest,
    target: WaitedTarget,
    runner: CommandRunner,
): ToolAnswer {
    val type =
        draftWithOptional(target.draft) { resolved ->
            Command.Type(
                request.text,
                resolved,
                windowOf(request.window),
                request.clear,
                target.waitMs,
                !request.noScroll,
            )
        }
    return typedOutcomeOf<CommandResult.Typed>(runner.runIfSupported(request.app, type)).toAnswer { answer ->
        succeeded(typeResultText(request.text, answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}
