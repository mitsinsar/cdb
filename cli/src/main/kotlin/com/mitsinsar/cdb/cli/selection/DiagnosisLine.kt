package com.mitsinsar.cdb.cli.selection

internal enum class DiagnosisKind(
    val wireName: String,
) {
    FAILED_LAUNCH("failedLaunch"),
    WITHOUT_AGENT("withoutAgent"),
    STALE_PORT_FILES("stalePortFiles"),
    NOTHING_RUNNING("nothingRunning"),
}

internal data class DiagnosisLine(
    val kind: DiagnosisKind,
    val message: String,
)
