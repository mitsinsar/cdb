package dev.cdb.cli.accessibility

import dev.cdb.inspector.audit.LabelFinding
import dev.cdb.inspector.audit.LabelProblem
import dev.cdb.inspector.audit.auditLabels
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.WindowTree

internal data class AccessibilityReport(
    val windows: List<AuditedWindow>,
    val isComplete: Boolean,
) {
    fun unlabelledControlCount(): Int = countOf(LabelProblem.UNLABELLED_CONTROL)

    fun unnamedElementCount(): Int = countOf(LabelProblem.UNNAMED_ELEMENT)

    private fun countOf(problem: LabelProblem): Int =
        windows.sumOf { audited -> audited.findings.count { finding -> finding.problem == problem } }
}

internal data class AuditedWindow(
    val window: WindowTree,
    val findings: List<LabelFinding>,
)

internal fun accessibilityReportOf(result: CommandResult.TreeResult): AccessibilityReport =
    AccessibilityReport(
        windows = result.windows.map { window -> AuditedWindow(window, auditLabels(window)) },
        isComplete = result.isComplete,
    )
