package com.mitsinsar.cdb.cli.state

import com.mitsinsar.cdb.cli.ExitCode

internal data class StatePrintout(
    val stdout: List<String>,
    val stderr: List<String>,
    val exitCode: ExitCode,
)
