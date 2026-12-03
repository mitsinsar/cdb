package com.mitsinsar.cdb.cli.shell

import com.github.ajalt.clikt.core.CliktCommand
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.StepCheck
import com.mitsinsar.cdb.cli.step.StepCheckResult
import com.mitsinsar.cdb.cli.step.StepEcho
import com.mitsinsar.cdb.cli.step.StepRequest
import com.mitsinsar.cdb.cli.step.StepRunner
import com.mitsinsar.cdb.cli.text.LINE_BREAK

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
    private val prompt = ShellPrompt(setup.app, setup.isTerminal, setup.echo)
    private var lastExitCode = ExitCode.DONE.value
    private var history = ShellHistory()

    fun run() {
        while (true) {
            val line = nextLine() ?: return prompt.endLine()
            when (val input = classifyLine(line)) {
                ShellInput.Exit -> return
                is ShellAction -> lastExitCode = handle(input)
            }
        }
    }

    private fun nextLine(): String? {
        prompt.show(lastExitCode)
        return setup.lines.readLine()
    }

    private fun handle(action: ShellAction): Int =
        when (action) {
            ShellAction.Blank -> {
                lastExitCode
            }

            is ShellAction.Help -> {
                showHelp(action.topic)
            }

            ShellAction.History -> {
                showHistory()
            }

            is ShellAction.Rerun -> {
                rerun(action.lineNumber)
            }

            is ShellAction.Run -> {
                runRemembered(action.words)
            }

            is ShellAction.Unsplittable -> {
                refuse(
                    ShellText.unsplittable(action.split),
                    ExitCode.BAD_USAGE,
                )
            }
        }

    private fun showHelp(topic: List<String>): Int {
        val exitCode = runner.run(StepRequest(topic + HELP_FLAG, app = null, isJson = false), setup.echo).exitCode
        if (topic.isEmpty()) setup.echo.echo(ShellText.OWN_WORDS + LINE_BREAK, isError = false)
        return exitCode
    }

    private fun showHistory(): Int {
        if (history.size == 0) return refuse(ShellText.NO_HISTORY_YET, ExitCode.DONE)
        history.lines().forEach { line -> setup.echo.echo(line + LINE_BREAK, isError = false) }
        return ExitCode.DONE.value
    }

    private fun rerun(lineNumber: String): Int {
        val entry =
            history.entry(lineNumber) ?: return refuse(ShellText.noEntry(lineNumber, history.size), ExitCode.BAD_USAGE)
        setup.echo.echo(entry.label + LINE_BREAK, isError = true)
        return runRemembered(entry.words)
    }

    private fun runRemembered(words: List<String>): Int {
        val check = stepCheck.check(words)
        history = history.withLine(words, check)
        return runLine(words, check)
    }

    private fun runLine(
        words: List<String>,
        check: StepCheckResult,
    ): Int =
        when (check) {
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
        setup.echo.echo(message + LINE_BREAK, isError = true)
        return exitCode.value
    }
}

// Clikt could not read an unusable line, so which of its words are typed text is unknown; none are shown.
private fun ShellHistory.withLine(
    words: List<String>,
    check: StepCheckResult,
): ShellHistory {
    if (check is StepCheckResult.Unusable) return addUnusable(words)
    return add(words)
}
