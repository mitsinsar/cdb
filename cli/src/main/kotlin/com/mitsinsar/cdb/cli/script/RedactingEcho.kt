package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.StepEcho
import com.mitsinsar.cdb.cli.text.LINE_BREAK

// A step may write one line in several pieces, so a secret can be split across writes. Each line is held until it
// ends (or the step does), then redacted whole, so output still streams line by line.
internal class RedactingEcho(
    private val echo: StepEcho,
    private val redaction: SecretRedaction,
) : StepEcho {
    private val unfinishedStdout = StringBuilder()
    private val unfinishedStderr = StringBuilder()

    override val stdoutLines: List<String> get() = echo.stdoutLines

    override val stderrLines: List<String> get() = echo.stderrLines

    override fun echo(
        message: String,
        isError: Boolean,
    ) {
        val unfinished = unfinishedOf(isError)
        unfinished.append(message)
        val finishedLength = unfinished.lastIndexOf(LINE_BREAK) + 1
        if (finishedLength == 0) return
        passOn(unfinished.substring(0, finishedLength), isError)
        unfinished.delete(0, finishedLength)
    }

    override fun flush() {
        passOnRest(isError = false)
        passOnRest(isError = true)
        echo.flush()
    }

    private fun passOnRest(isError: Boolean) {
        val unfinished = unfinishedOf(isError)
        if (unfinished.isEmpty()) return
        passOn(unfinished.toString(), isError)
        unfinished.clear()
    }

    private fun passOn(
        text: String,
        isError: Boolean,
    ) {
        echo.echo(redaction.redact(text), isError)
    }

    private fun unfinishedOf(isError: Boolean): StringBuilder = if (isError) unfinishedStderr else unfinishedStdout
}
