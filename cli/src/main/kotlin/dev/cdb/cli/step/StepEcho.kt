package dev.cdb.cli.step

internal fun interface StepEcho {
    fun echo(
        message: String,
        isError: Boolean,
    )

    val stdoutLines: List<String> get() = emptyList()

    val stderrLines: List<String> get() = emptyList()
}

internal object PassThroughEcho : StepEcho {
    override fun echo(
        message: String,
        isError: Boolean,
    ) {
        val stream = if (isError) System.err else System.out
        stream.print(message)
        stream.flush()
    }
}

internal class CapturingEcho(
    private val passErrorsThrough: Boolean,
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
        if (passErrorsThrough) PassThroughEcho.echo(message, isError = true)
    }
}

private fun linesOf(text: CharSequence): List<String> {
    if (text.isEmpty()) return emptyList()
    return text.removeSuffix("\n").lines()
}
