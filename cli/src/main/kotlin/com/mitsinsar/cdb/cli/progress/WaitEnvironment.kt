package com.mitsinsar.cdb.cli.progress

internal data class WaitEnvironment(
    val clock: () -> Long,
    val isStderrTerminal: Boolean,
)
