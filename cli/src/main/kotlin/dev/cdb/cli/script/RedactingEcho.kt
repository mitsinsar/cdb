package dev.cdb.cli.script

import dev.cdb.cli.step.StepEcho

internal class RedactingEcho(
    private val echo: StepEcho,
    private val redaction: SecretRedaction,
) : StepEcho {
    override val stdoutLines: List<String> get() = echo.stdoutLines

    override val stderrLines: List<String> get() = echo.stderrLines

    override fun echo(
        message: String,
        isError: Boolean,
    ) {
        echo.echo(redaction.redact(message), isError)
    }
}
