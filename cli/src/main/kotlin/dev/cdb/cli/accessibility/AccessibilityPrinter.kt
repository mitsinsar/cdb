package dev.cdb.cli.accessibility

import dev.cdb.cli.dump.nodeLine
import dev.cdb.cli.dump.windowHeader
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.cli.text.alignedLines
import dev.cdb.inspector.audit.LabelFinding
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.tree.UiNodeCodec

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
        return (blocks + summaryOf(report)).joinToString("\n")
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

    private fun summaryOf(report: AccessibilityReport): String {
        val controls = report.unlabelledControlCount()
        val elements = report.unnamedElementCount()
        val elementSentence = AccessibilityText.unnamedElements(elements).takeIf { elements > 0 }
        return listOfNotNull(controlSentenceOf(controls), elementSentence).joinToString(" ")
    }

    private fun controlSentenceOf(controls: Int): String {
        if (controls == 0) return AccessibilityText.EVERY_CONTROL_LABELLED
        return AccessibilityText.unlabelledControls(controls)
    }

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
