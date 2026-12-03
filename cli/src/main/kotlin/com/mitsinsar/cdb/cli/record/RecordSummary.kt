package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.CommandFailure

internal data class FailedFrames(
    val count: Int,
    val first: CommandFailure?,
) {
    fun plus(failure: CommandFailure): FailedFrames = FailedFrames(count + 1, first ?: failure)

    companion object {
        val NONE = FailedFrames(0, null)
    }
}

internal data class RecordSummary(
    val frames: Int,
    val durationMs: Long,
    val stoppedBy: StopReason,
    val scale: Double,
    val failures: FailedFrames = FailedFrames.NONE,
    val isEveryLaterFrameFailed: Boolean = false,
)
