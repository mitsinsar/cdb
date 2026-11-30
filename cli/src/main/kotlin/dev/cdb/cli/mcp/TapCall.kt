package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.gesture.TAP_KIND
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.gesture.chooseTapTarget
import dev.cdb.cli.gesture.gestureText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.TapRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun tapElement(
    request: TapRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector = ElementSelector(request.text, request.contains, request.tag, request.index)
    return when (val choice = chooseTapTarget(selector, request.at, TAP_PARAMETERS)) {
        is TapTargetChoice.Chosen -> tapTarget(request, choice.target, runner)
        is TapTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun tapTarget(
    request: TapRequest,
    target: TapTarget,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.run(request.app, Command.Tap(target, windowOf(request.window)))
    return typedOutcomeOf<CommandResult.Tapped>(outcome).toAnswer { answer ->
        val text = gestureText(TAP_KIND.pastTense, answer.result.node, target)
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}
