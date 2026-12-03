package com.mitsinsar.cdb.cli.step

import com.github.ajalt.clikt.core.CliktCommand

internal fun interface StepEcho {
    fun echo(
        message: String,
        isError: Boolean,
    )

    val stdoutLines: List<String> get() = emptyList()

    val stderrLines: List<String> get() = emptyList()

    fun flush() = Unit
}

internal fun echoThrough(command: CliktCommand): StepEcho =
    StepEcho { message, isError -> command.echo(message, trailingNewline = false, err = isError) }

internal class CapturingEcho(
    private val errorsPassedTo: StepEcho? = null,
) : StepEcho {
    private val stdout = StringBuilder()
    private val stderr = StringBuilder()

    override val stdoutLines: List<String> get() = linesOf(stdout)

    override val stderrLines: List<String> get() = linesOf(stderr)

    override fun echo(
        message: String,
        isError: Boolean,
    ) {
        if (!isError) {
            stdout.append(message)
            return
        }
        stderr.append(message)
        errorsPassedTo?.echo(message, isError = true)
    }
}

private fun linesOf(text: CharSequence): List<String> {
    if (text.isEmpty()) return emptyList()
    return text.removeSuffix("\n").lines()
}
