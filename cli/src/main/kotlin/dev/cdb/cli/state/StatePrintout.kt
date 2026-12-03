package dev.cdb.cli.state

import dev.cdb.cli.ExitCode

internal data class StatePrintout(
    val stdout: List<String>,
    val stderr: List<String>,
    val exitCode: ExitCode,
)
