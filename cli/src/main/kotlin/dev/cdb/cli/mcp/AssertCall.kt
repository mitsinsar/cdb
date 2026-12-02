package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.check.CheckChoice
import dev.cdb.cli.check.assertedText
import dev.cdb.cli.check.chooseAssertCheck
import dev.cdb.cli.check.chooseElementDraft
import dev.cdb.cli.draftWith
import dev.cdb.cli.gesture.TapDraftChoice
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.AssertRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun assertElement(
    request: AssertRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    return when (val choice = chooseElementDraft(selector, request.mark, ELEMENT_MARK_PARAMETERS)) {
        is TapDraftChoice.Chosen -> checkAndSend(request, choice.target, runner)
        is TapDraftChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun checkAndSend(
    request: AssertRequest,
    target: TargetDraft,
    runner: CommandRunner,
): ToolAnswer {
    val flags = request.check.asFlagValues(request.isGone)
    return when (val choice = chooseAssertCheck(flags, request.index != null, ASSERT_PARAMETERS)) {
        is CheckChoice.Chosen -> sendAssert(request, AssertedTarget(target, choice.check), runner)
        is CheckChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private data class AssertedTarget(
    val target: TargetDraft,
    val check: ElementCheck,
)

private fun sendAssert(
    request: AssertRequest,
    asserted: AssertedTarget,
    runner: CommandRunner,
): ToolAnswer {
    val window = windowOf(request.window)
    val draft = draftWith(asserted.target) { resolved -> Command.Assert(resolved, asserted.check, window) }
    return typedOutcomeOf<CommandResult.Asserted>(runner.runIfSupported(request.app, draft)).toAnswer { answer ->
        val text = assertedText(asserted.target, asserted.check, answer.result)
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}
