package dev.cdb.cli.wait

import dev.cdb.cli.AwaitedText
import dev.cdb.cli.DurationText
import dev.cdb.cli.MILLIS_PER_SECOND
import dev.cdb.cli.WaitText
import dev.cdb.cli.closestSuffix
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.text.expectedPhrase
import dev.cdb.cli.text.markText
import dev.cdb.cli.text.patternSelector
import dev.cdb.cli.text.pointText
import dev.cdb.cli.text.quoted
import dev.cdb.cli.text.roleAndName
import dev.cdb.cli.text.roleSelector
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.response.WaitOutcome
import dev.cdb.protocol.tree.Point
import java.util.Locale

private const val ELAPSED_MS_FIELD = "elapsedMs"
private const val ELAPSED_FORMAT = "%.1fs"

internal fun waitedText(
    outcome: WaitOutcome,
    elapsedMs: Long,
): String {
    val elapsedText = String.format(Locale.ROOT, ELAPSED_FORMAT, elapsedMs.toDouble() / MILLIS_PER_SECOND)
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
    wait: Command.Wait,
    elapsedMs: Long,
): String = WaitText.progress(awaitedBy(wait.condition, AwaitedText.IDLE_SUBJECT), elapsedMs / MILLIS_PER_SECOND)

internal fun gaveUpText(
    wait: Command.Wait,
    appLabel: String,
    timeout: AgentError.Timeout,
): String {
    val awaited = awaitedBy(wait.condition, appLabel) + placeOf(wait.condition, appLabel)
    return WaitText.gaveUp(DurationText.of(wait.timeoutMs), awaited) + endingOf(wait.condition, timeout)
}

private fun awaitedBy(
    condition: WaitCondition,
    idleSubject: String,
): String =
    when (condition) {
        is WaitCondition.Appears -> awaitedElement(condition.target)
        is WaitCondition.Gone -> AwaitedText.toDisappear(awaitedElement(condition.target))
        is WaitCondition.Changes -> AwaitedText.toChange(awaitedElement(condition.target))
        is WaitCondition.Holds -> AwaitedText.toHold(awaitedElement(condition.target), expectedPhrase(condition.check))
        WaitCondition.Idle -> AwaitedText.toGoIdle(idleSubject)
    }

private fun placeOf(
    condition: WaitCondition,
    appLabel: String,
): String =
    when (condition) {
        is WaitCondition.Appears, is WaitCondition.Changes, is WaitCondition.Holds -> AwaitedText.inApp(appLabel)
        is WaitCondition.Gone -> AwaitedText.fromApp(appLabel)
        WaitCondition.Idle -> ""
    }

private fun endingOf(
    condition: WaitCondition,
    timeout: AgentError.Timeout,
): String {
    if (condition != WaitCondition.Idle) return AwaitedText.SENTENCE_END + closestSuffix(timeout.closest)
    val busy = timeout.busy ?: return AwaitedText.SENTENCE_END
    return AwaitedText.busyReason(busy)
}

private fun awaitedElement(target: TapTarget): String =
    when (target) {
        is TapTarget.ByText -> awaitedText(target)
        is TapTarget.ByTag -> AwaitedText.tag(quoted(target.tag))
        is TapTarget.ByRole -> roleSelector(target.role)
        is TapTarget.At -> AwaitedText.point(pointText(Point(target.x, target.y)))
        is TapTarget.ByMark -> markText(target)
    }

private fun awaitedText(target: TapTarget.ByText): String =
    when (target.match) {
        TextMatch.EXACT -> quoted(target.text)
        TextMatch.CONTAINS -> AwaitedText.containedText(quoted(target.text))
        TextMatch.REGEX -> patternSelector(target.text)
    }
