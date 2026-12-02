package dev.cdb.cli.shell

import com.github.ajalt.clikt.core.CliktCommand
import dev.cdb.cli.ExitCode
import dev.cdb.cli.step.StepCheck
import dev.cdb.cli.step.StepCheckResult
import dev.cdb.cli.step.StepEcho
import dev.cdb.cli.step.StepRequest
import dev.cdb.cli.step.StepRunner

private const val HELP_FLAG = "--help"

internal data class ShellSessionSetup(
    val app: String,
    val isJson: Boolean,
    val isTerminal: Boolean,
    val lines: LineSource,
    val echo: StepEcho,
    val stepTree: () -> CliktCommand,
    val clock: () -> Long,
)

internal class ShellSession(
    private val setup: ShellSessionSetup,
) {
    private val runner = StepRunner(setup.stepTree, setup.clock)
    private val stepCheck = StepCheck(setup.stepTree)
    private var lastExitCode = ExitCode.DONE.value

    fun run() {
        generateSequence(::nextLine)
            .map(::classifyLine)
            .takeWhile { input -> input != ShellInput.Exit }
            .forEach { input -> lastExitCode = exitCodeOf(input) }
    }

    private fun nextLine(): String? {
        if (setup.isTerminal) setup.echo.echo(ShellText.prompt(setup.app, lastExitCode), isError = true)
        return setup.lines.readLine()
    }

    private fun exitCodeOf(input: ShellInput): Int =
        when (input) {
            ShellInput.Blank, ShellInput.Exit -> {
                lastExitCode
            }

            is ShellInput.Help -> {
                showHelp(input.topic)
            }

            ShellInput.History, is ShellInput.Rerun -> {
                refuse(ShellText.NO_HISTORY_YET, ExitCode.BAD_USAGE)
            }

            is ShellInput.Run -> {
                runLine(input.words)
            }

            is ShellInput.Unsplittable -> {
                refuse(
                    ShellText.unsplittable(input.problem, input.column),
                    ExitCode.BAD_USAGE,
                )
            }
        }

    private fun showHelp(topic: List<String>): Int {
        val exitCode = runner.run(StepRequest(topic + HELP_FLAG, app = null, isJson = false), setup.echo).exitCode
        if (topic.isEmpty()) setup.echo.echo(ShellText.OWN_WORDS + "\n", isError = false)
        return exitCode
    }

    private fun runLine(words: List<String>): Int =
        when (val check = stepCheck.check(words)) {
            is StepCheckResult.NotAStep -> {
                refuse(ShellText.notInShell(check.commandName), ExitCode.BAD_USAGE)
            }

            is StepCheckResult.Broken -> {
                refuse(
                    ShellText.checkBroke(check.error.stackTraceToString()),
                    ExitCode.AGENT_ERROR,
                )
            }

            is StepCheckResult.Valid, is StepCheckResult.Attaching, is StepCheckResult.Unusable -> {
                runStep(words)
            }
        }

    // A line the check finds unusable still runs, so Clikt prints its error exactly as cdb would.
    private fun runStep(words: List<String>): Int =
        runner.run(StepRequest(words, setup.app, setup.isJson), setup.echo).exitCode

    private fun refuse(
        message: String,
        exitCode: ExitCode,
    ): Int {
        setup.echo.echo(message + "\n", isError = true)
        return exitCode.value
    }
}
