package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.NodeWording
import com.mitsinsar.cdb.inspector.audit.AuditText
import com.mitsinsar.cdb.inspector.audit.LabelFinding
import com.mitsinsar.cdb.inspector.audit.LabelProblem
import com.mitsinsar.cdb.inspector.audit.auditLabels
import com.mitsinsar.cdb.inspector.audit.auditSummary
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal data class CapturedWindow(
    val appLabel: String,
    val screenshot: CommandResult.ScreenshotResult,
    val tree: WindowTree,
    val notes: List<String>,
    val durationMs: Long,
)

internal data class FindingRow(
    val id: Int,
    val problem: LabelProblem,
    val text: String,
)

internal data class SnapshotView(
    val captured: CapturedWindow,
    val rows: List<NodeRow>,
    val hitOrder: List<Int>,
    val findings: List<FindingRow>,
    val summary: String,
)

internal fun snapshotViewOf(
    captured: CapturedWindow,
    wording: NodeWording,
): SnapshotView {
    val findings = auditLabels(captured.tree)
    val context = RowContext(imageSizeOf(captured.screenshot), wording, problemsByPath(findings))
    val rows = nodeRowsOf(captured.tree, context)
    val findingRows = findingRowsOf(findings, rows)
    return SnapshotView(captured, rows, hitOrderOf(captured.tree, rows), findingRows, summaryOf(findingRows))
}

private fun summaryOf(findings: List<FindingRow>): String {
    if (findings.isEmpty()) return AuditText.EVERYTHING_NAMED_IN_WINDOW
    val unlabelledControls = findings.count { finding -> finding.problem == LabelProblem.UNLABELLED_CONTROL }
    return auditSummary(unlabelledControls, findings.size - unlabelledControls)
}

private fun problemsByPath(findings: List<LabelFinding>): Map<List<Int>, LabelProblem> =
    findings.associate { finding -> finding.path to finding.problem }

private fun findingRowsOf(
    findings: List<LabelFinding>,
    rows: List<NodeRow>,
): List<FindingRow> {
    val idsByPath = rows.associate { row -> row.path to row.id }
    return findings.mapNotNull { finding ->
        idsByPath[pathText(finding.path)]?.let { id ->
            FindingRow(id, finding.problem, AuditText.sentenceFor(finding.problem))
        }
    }
}
