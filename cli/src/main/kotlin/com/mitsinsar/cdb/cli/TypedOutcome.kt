package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.response.CommandResult

internal sealed interface TypedOutcome<out T : CommandResult> {
    data class Answered<T : CommandResult>(
        val answer: AppAnswer<T>,
    ) : TypedOutcome<T>

    data class Failed(
        val failure: CommandFailure,
    ) : TypedOutcome<Nothing>
}

internal inline fun <reified T : CommandResult> typedOutcomeOf(outcome: RunOutcome): TypedOutcome<T> =
    when (outcome) {
        is RunOutcome.Failed -> TypedOutcome.Failed(outcome.failure)
        is RunOutcome.Succeeded -> typedOutcomeOfSuccess(outcome)
    }

internal inline fun <reified T : CommandResult> typedOutcomeOfSuccess(outcome: RunOutcome.Succeeded): TypedOutcome<T> {
    val result = outcome.result as? T ?: return TypedOutcome.Failed(unexpectedResult(outcome.app))
    return TypedOutcome.Answered(AppAnswer(outcome.app, result, outcome.note))
}
