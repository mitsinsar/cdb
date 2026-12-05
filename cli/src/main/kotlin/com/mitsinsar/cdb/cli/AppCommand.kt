package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.requireObject
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.mitsinsar.cdb.protocol.response.CommandResult

internal data class ResolvedOptions(
    val app: String?,
    val json: Boolean,
)

internal abstract class AppCommand(
    name: String,
    appHelp: String = CliText.APP_OPTION_HELP,
) : CliktCommand(name = name) {
    private val ownOptions by AppOptions(appHelp)
    private val rootOptions by requireObject<AppOptions>()

    protected val options: ResolvedOptions
        get() = ResolvedOptions(app = ownOptions.app ?: rootOptions.app, json = ownOptions.json || rootOptions.json)

    protected fun exitWith(failure: CommandFailure): Nothing {
        echo(failureText(failure), err = true)
        throw ProgramResult(failure.exitCode.value)
    }

    protected inline fun <reified T : CommandResult> answerOrExit(outcome: RunOutcome): AppAnswer<T> =
        answerOrExit(typedOutcomeOf<T>(outcome))

    protected inline fun <reified T : CommandResult> typedAnswerOrExit(outcome: RunOutcome.Succeeded): AppAnswer<T> =
        answerOrExit(typedOutcomeOfSuccess<T>(outcome))

    protected fun <T : CommandResult> answerOrExit(outcome: TypedOutcome<T>): AppAnswer<T> =
        when (outcome) {
            is TypedOutcome.Answered -> {
                echoNote(outcome.answer)
                outcome.answer
            }

            is TypedOutcome.Failed -> {
                exitWith(outcome.failure)
            }
        }

    private fun echoNote(answer: AppAnswer<*>) {
        answer.note?.let { note -> echo(note, err = true) }
    }
}
