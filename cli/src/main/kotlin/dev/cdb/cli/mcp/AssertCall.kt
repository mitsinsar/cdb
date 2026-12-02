package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.check.CheckChoice
import dev.cdb.cli.check.assertedText
import dev.cdb.cli.check.chooseAssertCheck
import dev.cdb.cli.check.chooseElementTarget
import dev.cdb.cli.gesture.TapTargetChoice
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.AssertRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun assertElement(
    request: AssertRequest,
    runner: CommandRunner,
): ToolAnswer {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    return when (val choice = chooseElementTarget(selector, ELEMENT_PARAMETERS)) {
        is TapTargetChoice.Chosen -> checkAndSend(request, choice.target, runner)
        is TapTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun checkAndSend(
    request: AssertRequest,
    target: TapTarget,
    runner: CommandRunner,
): ToolAnswer {
    val flags = request.check.asFlagValues(request.isGone)
    return when (val choice = chooseAssertCheck(flags, request.index != null, ASSERT_PARAMETERS)) {
        is CheckChoice.Chosen -> sendAssert(request, assertionOf(request, target, choice.check), runner)
        is CheckChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun sendAssert(
    request: AssertRequest,
    assertion: Command.Assert,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.runIfSupported(request.app, assertion)
    return typedOutcomeOf<CommandResult.Asserted>(outcome).toAnswer { answer ->
        val text = assertedText(TargetDraft.Given(assertion.target), assertion.check, answer.result)
        succeeded(text, CommandResultCodec.encodeObject(answer.result))
    }
}

private fun assertionOf(
    request: AssertRequest,
    target: TapTarget,
    check: ElementCheck,
): Command.Assert = Command.Assert(target, check, windowOf(request.window))
