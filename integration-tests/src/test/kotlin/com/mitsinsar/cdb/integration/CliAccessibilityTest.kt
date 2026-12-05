package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val CHECK_FAILED_EXIT_CODE = 1
private const val UNNAMED_ELEMENT = "unnamedElement"
private const val UNLABELLED_CONTROL = "unlabelledControl"
private const val UNKNOWN_ROLE = "unknown"
private const val PUSH_BUTTON_ROLE = "push button"
private const val DIALOG_CLOSE_BUTTON = "Close"
private const val FLOOR_COMPOSE_VERSION = "1.5.12"

class CliAccessibilityTest {
    private val sharedUnnamedElements =
        listOf(
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "logo", "24x24"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, null, "40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "spinner", "24x24"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "double-target", "40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "long-target", "40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "hover-target", "40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "lines-end", "40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "card", "40x40"),
        )
    private val redSquare = ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, null, "100x100")
    private val dialogIconButton = ReportedFinding(UNLABELLED_CONTROL, PUSH_BUTTON_ROLE, null, "24x24")

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the sample's unnamed elements as json`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val audit =
            withSearchField(sample, cdbHome) { app ->
                auditOf(app, runCli(cdbHome, listOf("accessibility", "--json", "-w", "0")))
            }

        assertEquals(0, audit.result.statusCode, "Stderr: ${audit.result.stderr}")
        assertEquals(expectedUnnamedElements(sample), reportedFindingsOf(audit.findings))
        assertFoundNodesAreDumped(audit)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits one for the unlabelled control`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val audit =
            withSearchField(sample, cdbHome) { app ->
                openDialog(cdbHome)
                val waited = runCli(cdbHome, listOf("wait", "-w", DIALOG_TITLE, DIALOG_CLOSE_BUTTON))
                assertEquals(0, waited.statusCode, "Stderr: ${waited.stderr}")
                auditOf(app, runCli(cdbHome, listOf("accessibility", "--json", "-w", DIALOG_TITLE)))
            }

        val result = audit.result
        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stdout: ${result.stdout} Stderr: ${result.stderr}")
        assertEquals(listOf(dialogIconButton), reportedFindingsOf(audit.findings))
        assertFoundNodesAreDumped(audit)
    }

    private fun auditOf(
        app: SampleAppProcess,
        result: CliktCommandTestResult,
    ): Audit = Audit(result, findingsOf(result), dumpNodes(app))

    private fun findingsOf(result: CliktCommandTestResult): List<JsonObject> {
        if (result.stdout.isBlank()) return emptyList()
        val windows = parseObject(result.stdout.trim()).fields["windows"] as JsonArray
        return windows.items.flatMap { window ->
            ((window as JsonObject).fields["findings"] as JsonArray).items.map { finding -> finding as JsonObject }
        }
    }

    // Positions depend on the fonts and display of the machine, so a found node is checked against the dump instead.
    private fun assertFoundNodesAreDumped(audit: Audit) {
        val dumpedNodes = audit.dumpedNodes.map(::placedNodeOf).toSet()
        val foundNodes = audit.findings.map { finding -> placedNodeOf(finding.fields["node"] as JsonObject) }
        val undumpedNodes = foundNodes.filterNot { node -> node in dumpedNodes }
        assertEquals(emptyList<PlacedNode>(), undumpedNodes, "Found nodes the dump does not have")
    }

    // On Compose 1.5.12 the red square (a box with only a background) has no node of its own.
    private fun expectedUnnamedElements(sample: SampleAppBuild): List<ReportedFinding> =
        if (sample.composeVersion == FLOOR_COMPOSE_VERSION) sharedUnnamedElements else sharedUnnamedElements + redSquare

    private fun reportedFindingsOf(findings: List<JsonObject>): List<ReportedFinding> =
        findings.map { finding ->
            val node = placedNodeOf(finding.fields["node"] as JsonObject)
            val problem = (finding.fields["problem"] as JsonString).value
            ReportedFinding(problem, node.role, node.testTag, sizeOf(node.bounds))
        }

    private fun placedNodeOf(node: JsonObject): PlacedNode =
        PlacedNode(
            role = (node.fields["role"] as JsonString).value,
            testTag = (node.fields["testTag"] as? JsonString)?.value,
            bounds = boundsOf(node.fields["bounds"] as JsonObject),
        )

    private fun placedNodeOf(node: UiNode): PlacedNode = PlacedNode(node.role, node.testTag, node.bounds)

    private fun boundsOf(bounds: JsonObject): Bounds =
        Bounds(pointsOf(bounds, "x"), pointsOf(bounds, "y"), pointsOf(bounds, "width"), pointsOf(bounds, "height"))

    private fun pointsOf(
        bounds: JsonObject,
        field: String,
    ): Double = (bounds.fields[field] as JsonNumber).value

    private fun sizeOf(bounds: Bounds): String = "${bounds.width.toInt()}x${bounds.height.toInt()}"

    private data class Audit(
        val result: CliktCommandTestResult,
        val findings: List<JsonObject>,
        val dumpedNodes: List<UiNode>,
    )

    private data class PlacedNode(
        val role: String,
        val testTag: String?,
        val bounds: Bounds,
    )

    private data class ReportedFinding(
        val problem: String,
        val role: String,
        val testTag: String?,
        val size: String,
    )
}
