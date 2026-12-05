package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.pressedText
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.KeyRequest
import com.mitsinsar.cdb.mcp.tools.cdb.RequestedKey
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal fun pressKeys(
    request: KeyRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.on, request.contains, request.regex, request.onTag, request.role, request.index)
    val input = InputTargetInput(selector, request.onMark)
    val requested = RequestedWait(ON_WAIT_PARAMETERS, request.waitMs)
    return sendToWaitedTarget(input, requested) { target -> pressOn(request, target, runner) }
}

private fun pressOn(
    request: KeyRequest,
    target: WaitedTarget,
    runner: CommandRunner,
): ToolAnswer {
    val key =
        draftWithOptional(target.draft) { resolved ->
            Command.Key(
                request.keys.map(RequestedKey::keyPress),
                resolved,
                windowOf(request.window),
                target.waitMs,
                !request.noScroll,
            )
        }
    return typedOutcomeOf<CommandResult.Pressed>(runner.runIfSupported(request.app, key)).toAnswer { answer ->
        val text = pressedText(answer.result, request.keys.map(RequestedKey::spec))
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}
