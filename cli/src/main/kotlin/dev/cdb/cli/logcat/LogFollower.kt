package dev.cdb.cli.logcat

import dev.cdb.cli.CommandFailure

internal sealed interface FollowEnd {
    data class Stopped(
        val lineCount: Int,
        val exitNotes: List<String>,
    ) : FollowEnd

    data class TimedOut(
        val timeoutMs: Long,
    ) : FollowEnd

    data class AppExited(
        val notes: List<String>,
    ) : FollowEnd

    data class Failed(
        val failure: CommandFailure,
    ) : FollowEnd
}

internal class LogFollower(
    private val reader: LogReader,
    private val clock: () -> Long,
    private val pause: (Long) -> Unit,
) {
    fun follow(
        plan: FollowPlan,
        emit: (LogRead.Lines) -> Int,
        shouldStop: (Int) -> Boolean,
    ): FollowEnd {
        val startMs = clock()
        val timeoutMs = plan.timeoutMs
        var lineCount = 0
        while (true) {
            val remainingMs = timeoutMs?.let { limitMs -> limitMs - (clock() - startMs) }
            if (timeoutMs != null && remainingMs != null && remainingMs <= 0) return FollowEnd.TimedOut(timeoutMs)
            pause(minOf(LOGCAT_POLL_MS, remainingMs ?: LOGCAT_POLL_MS))
            val read = reader.readNew()
            when (read) {
                is LogRead.Lines -> lineCount += emit(read)
                is LogRead.Ended -> lineCount += emit(LogRead.Lines(read.lines, emptyList()))
                is LogRead.Failed -> return FollowEnd.Failed(read.failure)
            }
            if (shouldStop(lineCount)) return FollowEnd.Stopped(lineCount, exitNotesIn(read))
            if (read is LogRead.Ended) return FollowEnd.AppExited(read.notes)
        }
    }
}

internal fun exitNotesOf(end: FollowEnd): List<String> =
    when (end) {
        is FollowEnd.Stopped -> end.exitNotes
        is FollowEnd.AppExited -> end.notes
        is FollowEnd.TimedOut, is FollowEnd.Failed -> emptyList()
    }

private fun exitNotesIn(read: LogRead): List<String> {
    if (read is LogRead.Ended) return read.notes
    return emptyList()
}
