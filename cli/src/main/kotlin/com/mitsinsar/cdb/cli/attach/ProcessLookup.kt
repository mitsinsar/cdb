package com.mitsinsar.cdb.cli.attach

internal sealed interface ProcessLookup {
    data object NotRunning : ProcessLookup

    data class Running(
        val user: String?,
    ) : ProcessLookup
}
