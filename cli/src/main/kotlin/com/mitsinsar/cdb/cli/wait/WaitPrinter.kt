package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.AwaitedText
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.MILLIS_PER_SECOND
import com.mitsinsar.cdb.cli.WaitText
import com.mitsinsar.cdb.cli.closestSuffix
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.text.roleAndName
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.WaitOutcome

private const val ELAPSED_MS_FIELD = "elapsedMs"

internal fun waitedText(
    outcome: WaitOutcome,
    elapsedMs: Long,
): String {
    val elapsedText = DurationText.elapsed(elapsedMs)
    return when (outcome) {
        is WaitOutcome.Found -> WaitText.found(roleAndName(outcome.node), elapsedText)
        is WaitOutcome.Changed -> WaitText.changed(roleAndName(outcome.node), elapsedText)
        WaitOutcome.Gone -> WaitText.gone(elapsedText)
        WaitOutcome.Idle -> WaitText.idle(elapsedText)
    }
}

internal fun waitedJson(
    result: CommandResult.Waited,
    elapsedMs: Long,
): JsonObject {
    val fields = CommandResultCodec.encodeObject(result).fields + (ELAPSED_MS_FIELD to jsonNumber(elapsedMs))
    return JsonObject(fields)
}

internal fun progressLine(
    condition: ConditionDraft,
    elapsedMs: Long,
): String = WaitText.progress(awaitedBy(condition, AwaitedText.IDLE_SUBJECT), elapsedMs / MILLIS_PER_SECOND)

internal fun gaveUpText(
    wait: Command.Wait,
    appLabel: String,
    timeout: AgentError.Timeout,
): String {
    val condition = conditionDraftOf(wait.condition)
    val awaited = awaitedBy(condition, appLabel) + placeOf(condition, appLabel)
    return WaitText.gaveUp(DurationText.of(wait.timeoutMs), awaited) + endingOf(condition, timeout)
}

private fun placeOf(
    condition: ConditionDraft,
    appLabel: String,
): String {
    if (condition !is ConditionDraft.OnElement) return ""
    if (condition.expectation == ElementExpectation.Gone) return AwaitedText.fromApp(appLabel)
    return AwaitedText.inApp(appLabel)
}

private fun endingOf(
    condition: ConditionDraft,
    timeout: AgentError.Timeout,
): String {
    if (condition != ConditionDraft.Idle) return AwaitedText.SENTENCE_END + closestSuffix(timeout.closest)
    val busy = timeout.busy ?: return AwaitedText.SENTENCE_END
    return AwaitedText.busyReason(busy)
}
