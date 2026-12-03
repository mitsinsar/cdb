package com.mitsinsar.cdb.cli.step

internal const val FLUSHED_LINE = "flushed"

internal class FlushRecordingEcho : StepEcho {
    private var isFlushed = false

    override val stdoutLines: List<String> get() = if (isFlushed) listOf(FLUSHED_LINE) else emptyList()

    override fun echo(
        message: String,
        isError: Boolean,
    ) = Unit

    override fun flush() {
        isFlushed = true
    }
}
