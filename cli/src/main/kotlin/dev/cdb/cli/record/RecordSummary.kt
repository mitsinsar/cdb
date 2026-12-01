package dev.cdb.cli.record

internal data class RecordSummary(
    val frames: Int,
    val durationMs: Long,
    val stoppedBy: StopReason,
    val scale: Double,
)
