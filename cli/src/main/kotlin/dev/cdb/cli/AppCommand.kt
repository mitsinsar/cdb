package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.requireObject
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import dev.cdb.protocol.response.CommandResult

internal data class ResolvedOptions(
    val app: String?,
    val json: Boolean,
)

internal abstract class AppCommand(
    name: String,
) : CliktCommand(name = name) {
    private val ownOptions by AppOptions()
    private val rootOptions by requireObject<AppOptions>()

    protected val options: ResolvedOptions
        get() = ResolvedOptions(app = ownOptions.app ?: rootOptions.app, json = ownOptions.json || rootOptions.json)

    protected fun exitWith(failure: CommandFailure): Nothing {
        echo(failure.message, err = true)
        throw ProgramResult(failure.exitCode.value)
    }

    protected inline fun <reified T : CommandResult> answerOrExit(outcome: RunOutcome): AppAnswer<T> =
        when (outcome) {
            is RunOutcome.Failed -> exitWith(outcome.failure)
            is RunOutcome.Succeeded -> typedAnswerOrExit(outcome)
        }

    protected inline fun <reified T : CommandResult> typedAnswerOrExit(outcome: RunOutcome.Succeeded): AppAnswer<T> {
        val result = outcome.result as? T ?: exitWith(unexpectedResult(outcome.app))
        return AppAnswer(outcome.app, result)
    }
}
