package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.selection.DiagnosisKind
import com.mitsinsar.cdb.cli.selection.DiagnosisLine

internal const val RECENT_LAUNCH_MS = 600_000L

internal fun diagnose(evidence: NoAppEvidence): List<DiagnosisLine> {
    val causes = listOfNotNull(failedLaunchLine(evidence)) + withoutAgentLines(evidence)
    val cleanup = listOfNotNull(stalePortFilesLine(evidence.removedStale))
    if (causes.isNotEmpty()) return causes + cleanup
    return cleanup + DiagnosisLine(DiagnosisKind.NOTHING_RUNNING, NoAppDiagnosisText.NOTHING_RUNNING)
}

private fun failedLaunchLine(evidence: NoAppEvidence): DiagnosisLine? {
    val newest = evidence.launches.firstOrNull() ?: return null
    if (!isRecent(newest, evidence.nowMs)) return null
    return DiagnosisLine(DiagnosisKind.FAILED_LAUNCH, NoAppDiagnosisText.failedLaunch(newest))
}

private fun isRecent(
    launch: ExitedLaunch,
    nowMs: Long,
): Boolean = nowMs - launch.startedAtMs in 0..RECENT_LAUNCH_MS

private fun withoutAgentLines(evidence: NoAppEvidence): List<DiagnosisLine> =
    evidence.jvms
        .sortedBy { jvm -> jvm.pid }
        .map { jvm -> DiagnosisLine(DiagnosisKind.WITHOUT_AGENT, NoAppDiagnosisText.withoutAgent(jvm.name, jvm.pid)) }

private fun stalePortFilesLine(removedStale: Int): DiagnosisLine? {
    if (removedStale <= 0) return null
    return DiagnosisLine(DiagnosisKind.STALE_PORT_FILES, NoAppDiagnosisText.stalePortFiles(removedStale))
}
