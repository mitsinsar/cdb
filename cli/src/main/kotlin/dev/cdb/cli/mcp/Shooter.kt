package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.marks.MarkStore

internal data class Shooter(
    val runner: CommandRunner,
    val marks: MarkStore,
)
