package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.typedOutcomeOfSuccess
import com.mitsinsar.cdb.cli.wait.ConditionChoice
import com.mitsinsar.cdb.cli.wait.ConditionDraft
import com.mitsinsar.cdb.cli.wait.ConditionFlags
import com.mitsinsar.cdb.cli.wait.chooseCondition
import com.mitsinsar.cdb.cli.wait.waitDraftOf
import com.mitsinsar.cdb.cli.wait.waitFailureOf
import com.mitsinsar.cdb.cli.wait.waitedJson
import com.mitsinsar.cdb.cli.wait.waitedText
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_QUIET_FOR_MS
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_TIMEOUT_MS
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.WaitRequest
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class WaitCall(
    private val runner: CommandRunner,
    private val clock: () -> Long,
) {
    fun waitFor(request: WaitRequest): ToolAnswer =
        when (val choice = chooseCondition(conditionFlagsOf(request), WAIT_PARAMETERS)) {
            is ConditionChoice.Chosen -> waitUntil(request, choice.condition)
            is ConditionChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
        }

    private fun waitUntil(
        request: WaitRequest,
        condition: ConditionDraft,
    ): ToolAnswer {
        val draft = waitDraftOf(condition) { awaited -> waitCommandOf(request, awaited) }
        val startMs = clock()
        val outcome = runner.runIfSupported(request.app, draft)
        val elapsedMs = clock() - startMs
        return when (outcome) {
            is RunOutcome.Failed -> failedWith(waitFailureOf(outcome))
            is RunOutcome.Succeeded -> waitedAnswer(outcome, elapsedMs)
        }
    }
}

private fun conditionFlagsOf(request: WaitRequest): ConditionFlags {
    val selector =
        ElementSelector(request.text, request.contains, request.regex, request.tag, request.role, request.index)
    val check = request.check.asFlagValues()
    return ConditionFlags(selector, request.gone, request.changes, request.idle, check, request.mark)
}

private fun waitCommandOf(
    request: WaitRequest,
    condition: WaitCondition,
): Command.Wait =
    Command.Wait(
        condition,
        windowOf(request.window),
        request.timeoutMs ?: DEFAULT_WAIT_TIMEOUT_MS,
        request.pollMs ?: DEFAULT_WAIT_POLL_MS,
        request.quietForMs ?: DEFAULT_WAIT_QUIET_FOR_MS,
    )

private fun waitedAnswer(
    outcome: RunOutcome.Succeeded,
    elapsedMs: Long,
): ToolAnswer =
    typedOutcomeOfSuccess<CommandResult.Waited>(outcome).toAnswer { answer ->
        succeeded(waitedText(answer.result.outcome, elapsedMs), waitedJson(answer.result, elapsedMs))
    }
