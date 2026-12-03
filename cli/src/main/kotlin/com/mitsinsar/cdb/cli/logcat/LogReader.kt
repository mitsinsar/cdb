package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CommandFailure

internal sealed interface LogRead {
    data class Lines(
        val lines: List<LogLine>,
        val notes: List<String>,
    ) : LogRead

    data class Ended(
        val lines: List<LogLine>,
        val notes: List<String>,
    ) : LogRead

    data class Failed(
        val failure: CommandFailure,
    ) : LogRead
}

internal interface LogReader {
    fun readNew(): LogRead
}
