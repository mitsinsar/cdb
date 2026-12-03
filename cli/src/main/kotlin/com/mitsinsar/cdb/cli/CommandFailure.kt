package com.mitsinsar.cdb.cli

internal data class CommandFailure(
    val exitCode: ExitCode,
    val message: String,
)
