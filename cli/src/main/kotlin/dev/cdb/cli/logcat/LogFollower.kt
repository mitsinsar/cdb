package dev.cdb.cli.logcat

import dev.cdb.cli.CommandFailure

internal sealed interface FollowEnd {
    data object TimedOut : FollowEnd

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
        emit: (LogRead.Lines) -> Unit,
    ): FollowEnd {
        val startMs = clock()
        while (true) {
            val remainingMs = plan.timeoutMs?.let { timeoutMs -> timeoutMs - (clock() - startMs) }
            if (remainingMs != null && remainingMs <= 0) return FollowEnd.TimedOut
            pause(minOf(LOGCAT_POLL_MS, remainingMs ?: LOGCAT_POLL_MS))
            when (val read = reader.readNew()) {
                is LogRead.Lines -> emit(read)
                is LogRead.Ended -> return exited(read, emit)
                is LogRead.Failed -> return FollowEnd.Failed(read.failure)
            }
        }
    }

    private fun exited(
        ended: LogRead.Ended,
        emit: (LogRead.Lines) -> Unit,
    ): FollowEnd {
        emit(LogRead.Lines(ended.lines, emptyList()))
        return FollowEnd.AppExited(ended.notes)
    }
}
