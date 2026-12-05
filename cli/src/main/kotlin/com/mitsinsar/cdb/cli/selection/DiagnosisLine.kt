package com.mitsinsar.cdb.cli.selection

internal enum class DiagnosisKind {
    FAILED_LAUNCH,
    WITHOUT_AGENT,
    STALE_PORT_FILES,
    NOTHING_RUNNING,
}

internal data class DiagnosisLine(
    val kind: DiagnosisKind,
    val message: String,
)
