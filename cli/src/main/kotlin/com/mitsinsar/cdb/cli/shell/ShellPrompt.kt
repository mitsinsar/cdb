package com.mitsinsar.cdb.cli.shell

import com.mitsinsar.cdb.cli.step.StepEcho
import com.mitsinsar.cdb.cli.text.LINE_BREAK

internal class ShellPrompt(
    private val app: String,
    private val isTerminal: Boolean,
    private val echo: StepEcho,
) {
    fun show(lastExitCode: Int) {
        if (isTerminal) echo.echo(ShellText.prompt(app, lastExitCode), isError = true)
    }

    fun endLine() {
        if (isTerminal) echo.echo(LINE_BREAK, isError = true)
    }
}
