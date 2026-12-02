package dev.cdb.cli.shell

import dev.cdb.cli.step.StepEcho

internal class ShellPrompt(
    private val app: String,
    private val isTerminal: Boolean,
    private val echo: StepEcho,
) {
    fun show(lastExitCode: Int) {
        if (isTerminal) echo.echo(ShellText.prompt(app, lastExitCode), isError = true)
    }

    fun endLine() {
        if (isTerminal) echo.echo(LINE_END, isError = true)
    }
}
