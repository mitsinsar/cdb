package dev.cdb.inspector.view

import dev.cdb.inspector.NodeWording
import dev.cdb.inspector.audit.AuditText
import dev.cdb.inspector.audit.LabelFinding
import dev.cdb.inspector.audit.LabelProblem
import dev.cdb.inspector.audit.auditLabels
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.WindowTree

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
)

internal fun snapshotViewOf(
    captured: CapturedWindow,
    wording: NodeWording,
): SnapshotView {
    val findings = auditLabels(captured.tree)
    val context = RowContext(imageSizeOf(captured.screenshot), wording, problemsByPath(findings))
    val rows = nodeRowsOf(captured.tree, context)
    return SnapshotView(captured, rows, hitOrderOf(rows), findingRowsOf(findings, rows))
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
