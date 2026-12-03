package com.mitsinsar.cdb.cli.step

internal data class StepOutcome(
    val exitCode: Int,
    val stdoutLines: List<String>,
    val stderrLines: List<String>,
    val durationMs: Long,
)
