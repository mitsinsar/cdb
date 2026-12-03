package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.json.toJsonText
import java.time.ZoneId

internal data class LineFormat(
    val isJson: Boolean,
    val zone: ZoneId,
)

internal data class LogcatSinks(
    val printLines: (String) -> Unit,
    val printNote: (String) -> Unit,
)

internal sealed interface PrintOutcome {
    data class Printed(
        val lineCount: Int,
    ) : PrintOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : PrintOutcome
}

internal class LogBatchPrinter(
    private val filter: LogFilter,
    private val format: LineFormat,
    private val sinks: LogcatSinks,
) {
    fun print(
        batch: LogRead.Lines,
        tail: Int?,
    ): PrintOutcome = printChosen(batch) { passed -> lastLines(passed, tail) }

    fun printFollowed(
        batch: LogRead.Lines,
        expectation: LogExpectation,
    ): PrintOutcome {
        if (expectation == LogExpectation.NONE) return print(batch, tail = null)
        return printChosen(batch, ::firstEntry)
    }

    private fun printChosen(
        batch: LogRead.Lines,
        choose: (List<LogLine>) -> List<LogLine>,
    ): PrintOutcome {
        val passed =
            when (val outcome = filter.filter(batch.lines)) {
                is FilterOutcome.Passed -> outcome.lines
                is FilterOutcome.TooExpensive -> return PrintOutcome.Failed(tooExpensive(outcome.pattern))
            }
        batch.notes.forEach(sinks.printNote)
        val shown = choose(passed)
        if (shown.isNotEmpty()) sinks.printLines(shown.joinToString("\n", transform = ::render))
        return PrintOutcome.Printed(shown.size)
    }

    private fun render(line: LogLine): String {
        if (format.isJson) return LogPrinter.json(line).toJsonText()
        return LogPrinter.text(line, format.zone)
    }
}

private fun tooExpensive(pattern: String): CommandFailure =
    CommandFailure(ExitCode.BAD_USAGE, LogcatText.tooExpensive(pattern))
