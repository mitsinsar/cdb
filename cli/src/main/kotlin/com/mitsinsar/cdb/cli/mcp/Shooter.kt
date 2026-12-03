package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.marks.MarkStore

internal data class Shooter(
    val runner: CommandRunner,
    val marks: MarkStore,
)
