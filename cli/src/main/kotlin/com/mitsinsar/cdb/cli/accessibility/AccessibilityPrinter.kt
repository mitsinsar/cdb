package com.mitsinsar.cdb.cli.accessibility

import com.mitsinsar.cdb.cli.dump.nodeLine
import com.mitsinsar.cdb.cli.dump.windowHeader
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.inspector.audit.LabelFinding
import com.mitsinsar.cdb.inspector.audit.auditSummary
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.tree.UiNodeCodec

private const val FINDING_INDENT = "  "

internal object AccessibilityPrinter {
    fun text(
        report: AccessibilityReport,
        appLabel: String,
    ): String {
        if (report.unlabelledControlCount() == 0 && report.unnamedElementCount() == 0) {
            return AccessibilityText.everythingNamed(appLabel)
        }
        val blocks = report.windows.filter { audited -> audited.findings.isNotEmpty() }.flatMap(::windowLines)
        val summary = auditSummary(report.unlabelledControlCount(), report.unnamedElementCount())
        return (blocks + summary).joinToString("\n")
    }

    fun json(report: AccessibilityReport): JsonObject =
        jsonObjectOf(
            "windows" to JsonArray(report.windows.map(::windowJson)),
            "unlabelledControls" to jsonNumber(report.unlabelledControlCount().toLong()),
            "unnamedElements" to jsonNumber(report.unnamedElementCount().toLong()),
            "isComplete" to JsonBoolean(report.isComplete),
        )

    private fun windowLines(audited: AuditedWindow): List<String> {
        val rows = audited.findings.map(::findingRow)
        return listOf(windowHeader(audited.window)) + alignedLines(rows).map { line -> FINDING_INDENT + line }
    }

    private fun findingRow(finding: LabelFinding): List<String> =
        listOf(AccessibilityText.problemWords(finding.problem), nodeLine(finding.node))

    private fun windowJson(audited: AuditedWindow): JsonObject =
        jsonObjectOf(
            "index" to jsonNumber(audited.window.index.toLong()),
            "title" to JsonString(audited.window.title),
            "findings" to JsonArray(audited.findings.map(::findingJson)),
        )

    private fun findingJson(finding: LabelFinding): JsonObject =
        jsonObjectOf(
            "problem" to JsonString(finding.problem.wireName),
            "node" to UiNodeCodec.encodeFlatObject(finding.node),
        )
}
