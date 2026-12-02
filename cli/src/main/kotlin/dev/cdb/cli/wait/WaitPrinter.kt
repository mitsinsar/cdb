package dev.cdb.cli.wait

import dev.cdb.cli.AwaitedText
import dev.cdb.cli.DurationText
import dev.cdb.cli.MILLIS_PER_SECOND
import dev.cdb.cli.WaitText
import dev.cdb.cli.closestSuffix
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.text.roleAndName
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.response.WaitOutcome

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
