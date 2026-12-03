package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.unexpectedResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.LOGS_MAX_LIMIT
import com.mitsinsar.cdb.protocol.request.LOG_BUFFER_MAX_ENTRIES
import com.mitsinsar.cdb.protocol.response.CommandResult

internal const val AGENT_GONE_EXIT_WAIT_MS = 5_000L
internal const val AGENT_MAX_FETCHES_PER_READ = LOG_BUFFER_MAX_ENTRIES / LOGS_MAX_LIMIT + 1

private sealed interface Fetched {
    data class Batch(
        val batch: CommandResult.LogBatch,
    ) : Fetched

    data class Failed(
        val failure: CommandFailure,
    ) : Fetched
}

private class Collected {
    val lines = mutableListOf<LogLine>()
    val notes = mutableListOf<String>()
}

internal class AgentLogReader(
    private val app: PortFile,
    private val send: (Command.Logs) -> RunOutcome,
    private val awaitExit: (Long, Long) -> Boolean,
) : LogReader {
    private val classifier = LineClassifier()
    private var cursor = CaptureCursor(captureStartedAt = null, lastSeq = 0L)

    override fun readNew(): LogRead {
        val collected = Collected()
        repeat(AGENT_MAX_FETCHES_PER_READ) {
            val batch =
                when (val fetched = fetch()) {
                    is Fetched.Batch -> fetched.batch
                    is Fetched.Failed -> return failedRead(fetched.failure, collected)
                }
            val reading = readingOf(batch, cursor, app.name)
            take(reading, batch, collected)
            if (reading is BatchReading.Read && !batch.hasMore) return LogRead.Lines(collected.lines, collected.notes)
        }
        return LogRead.Lines(collected.lines, collected.notes)
    }

    private fun fetch(): Fetched =
        when (val outcome = send(Command.Logs(cursor.lastSeq, LOGS_MAX_LIMIT))) {
            is RunOutcome.Failed -> Fetched.Failed(outcome.failure)
            is RunOutcome.Succeeded -> batchOf(outcome.result)
        }

    private fun batchOf(result: CommandResult): Fetched {
        val batch = result as? CommandResult.LogBatch ?: return Fetched.Failed(unexpectedResult(app))
        return Fetched.Batch(batch)
    }

    private fun take(
        reading: BatchReading,
        batch: CommandResult.LogBatch,
        collected: Collected,
    ) {
        when (reading) {
            BatchReading.Restarted -> {
                cursor = CaptureCursor(batch.captureStartedAt, lastSeq = 0L)
                collected.notes += LogcatNoteText.CAPTURE_RESTARTED
            }

            is BatchReading.Read -> {
                collected.notes += reading.notes
                collected.lines += batch.entries.map(classifier::fromEntry)
                cursor = CaptureCursor(batch.captureStartedAt, batch.entries.lastOrNull()?.seq ?: cursor.lastSeq)
            }
        }
    }

    // The agent's shutdown hook removes the port file while the app is still exiting, so an app that has answered
    // before is given a moment to end before its silence counts as a failure.
    private fun exitWaitMs(): Long = if (cursor.captureStartedAt == null) 0L else AGENT_GONE_EXIT_WAIT_MS

    private fun failedRead(
        failure: CommandFailure,
        collected: Collected,
    ): LogRead {
        if (!awaitExit(app.pid, exitWaitMs())) return LogRead.Failed(failure)
        val exited = LogcatNoteText.exited(CliText.appLabel(app.name, app.pid))
        return LogRead.Ended(collected.lines, collected.notes + exited)
    }
}
