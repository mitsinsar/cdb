package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.CommandResult

internal data class CaptureCursor(
    val captureStartedAt: String?,
    val lastSeq: Long,
)

internal sealed interface BatchReading {
    data class Read(
        val notes: List<String>,
    ) : BatchReading

    data object Restarted : BatchReading
}

internal fun readingOf(
    batch: CommandResult.LogBatch,
    cursor: CaptureCursor,
    appName: String,
): BatchReading {
    if (isRestart(batch, cursor)) return BatchReading.Restarted
    return BatchReading.Read(listOfNotNull(captureStartedNote(batch, appName), notKeptNote(batch, cursor)))
}

private fun isRestart(
    batch: CommandResult.LogBatch,
    cursor: CaptureCursor,
): Boolean {
    val knownStart = cursor.captureStartedAt ?: return false
    val firstSeq = batch.entries.firstOrNull()?.seq
    return batch.captureStartedAt != knownStart || (firstSeq != null && firstSeq <= cursor.lastSeq)
}

private fun captureStartedNote(
    batch: CommandResult.LogBatch,
    appName: String,
): String? = LogcatNoteText.captureStarted(appName).takeIf { batch.isNewCapture }

private fun notKeptNote(
    batch: CommandResult.LogBatch,
    cursor: CaptureCursor,
): String? {
    val firstSeq = batch.entries.firstOrNull()?.seq ?: return null
    val notKept = firstSeq - cursor.lastSeq - 1
    if (cursor.lastSeq == 0L || notKept <= 0) return null
    return LogcatNoteText.linesNotKept(notKept)
}
