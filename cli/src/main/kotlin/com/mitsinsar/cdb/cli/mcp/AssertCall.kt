package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.check.CheckChoice
import com.mitsinsar.cdb.cli.check.assertedText
import com.mitsinsar.cdb.cli.check.chooseAssertCheck
import com.mitsinsar.cdb.cli.check.chooseElementDraft
import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.gesture.TapDraftChoice
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.AssertRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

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
