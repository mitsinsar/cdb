package dev.cdb.cli

internal data class CommandFailure(
    val exitCode: ExitCode,
    val message: String,
)
