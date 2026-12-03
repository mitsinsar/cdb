package com.mitsinsar.cdb.cli.step

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.context
import com.mitsinsar.cdb.cli.APP_FLAG
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.JSON_FLAG
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.text.LINE_BREAK

internal data class StepRequest(
    val words: List<String>,
    val app: String?,
    val isJson: Boolean,
)

internal class StepRunner(
    private val stepTree: () -> CliktCommand,
    private val clock: () -> Long,
) {
    fun run(
        request: StepRequest,
        echo: StepEcho,
    ): StepOutcome {
        val startMs = clock()
        val tree = treeEchoingTo(echo)
        val exitCode = exitCodeOf(tree, argumentsOf(request), echo)
        echo.flush()
        return StepOutcome(exitCode, echo.stdoutLines, echo.stderrLines, clock() - startMs)
    }

    private fun treeEchoingTo(echo: StepEcho): CliktCommand =
        stepTree().context {
            echoMessage = { _, message, trailingNewline, isError ->
                echo.echo(echoedText(message, trailingNewline), isError)
            }
        }
}

private fun echoedText(
    message: Any?,
    trailingNewline: Boolean,
): String {
    if (!trailingNewline) return message.toString()
    return "$message$LINE_BREAK"
}

private fun argumentsOf(request: StepRequest): List<String> =
    buildList {
        if (request.app != null) addAll(listOf(APP_FLAG, request.app))
        if (request.isJson) add(JSON_FLAG)
        addAll(request.words)
    }

private fun exitCodeOf(
    tree: CliktCommand,
    arguments: List<String>,
    echo: StepEcho,
): Int =
    runCatching { tree.parseWithExitCodes(arguments) }.fold(
        onSuccess = { ExitCode.DONE.value },
        onFailure = { failure -> exitCodeOfFailure(tree, failure, echo) },
    )

// A ProgramResult is a CliktError and a CliktError is an Exception, so the order of the branches matters. An
// interruption is not the command failing: it is passed on so whoever cancelled the step can stop.
private fun exitCodeOfFailure(
    tree: CliktCommand,
    failure: Throwable,
    echo: StepEcho,
): Int =
    when (failure) {
        is ProgramResult -> {
            failure.statusCode
        }

        is CliktError -> {
            tree.echoFormattedHelp(failure)
            failure.statusCode
        }

        is InterruptedException -> {
            throw failure
        }

        is Exception -> {
            echo.echo(failure.stackTraceToString(), isError = true)
            ExitCode.AGENT_ERROR.value
        }

        else -> {
            throw failure
        }
    }
