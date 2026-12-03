package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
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
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "logo", "0,169 24x24"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, null, "0,193 40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "spinner", "300,209 24x24"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "double-target", "620,0 40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "long-target", "620,40 40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "hover-target", "620,97 40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "lines-end", "620,648 40x40"),
            ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, "card", "620,233 40x40"),
        )
    private val redSquare = ReportedFinding(UNNAMED_ELEMENT, UNKNOWN_ROLE, null, "400,250 100x100")
    private val dialogIconButton = ReportedFinding(UNLABELLED_CONTROL, PUSH_BUTTON_ROLE, null, "12,77 24x24")

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the sample's unnamed elements as json`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withSearchField(sample, cdbHome) { runCli(cdbHome, listOf("accessibility", "--json", "-w", "0")) }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals(expectedUnnamedElements(sample), reportedFindingsOf(parseObject(result.stdout.trim())))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits one for the unlabelled control`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withSearchField(sample, cdbHome) {
                openDialog(cdbHome)
                val waited = runCli(cdbHome, listOf("wait", "-w", DIALOG_TITLE, DIALOG_CLOSE_BUTTON))
                assertEquals(0, waited.statusCode, "Stderr: ${waited.stderr}")
                runCli(cdbHome, listOf("accessibility", "--json", "-w", DIALOG_TITLE))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stdout: ${result.stdout} Stderr: ${result.stderr}")
        assertEquals(listOf(dialogIconButton), reportedFindingsOf(parseObject(result.stdout.trim())))
    }

    // On Compose 1.5.12 the red square (a box with only a background) has no node of its own.
    private fun expectedUnnamedElements(sample: SampleAppBuild): List<ReportedFinding> =
        if (sample.composeVersion == FLOOR_COMPOSE_VERSION) sharedUnnamedElements else sharedUnnamedElements + redSquare

    private fun reportedFindingsOf(report: JsonObject): List<ReportedFinding> =
        (report.fields["windows"] as JsonArray).items.flatMap { window ->
            ((window as JsonObject).fields["findings"] as JsonArray).items.map { finding ->
                reportedFindingOf(finding as JsonObject)
            }
        }

    private fun reportedFindingOf(finding: JsonObject): ReportedFinding {
        val node = finding.fields["node"] as JsonObject
        return ReportedFinding(
            problem = (finding.fields["problem"] as JsonString).value,
            role = (node.fields["role"] as JsonString).value,
            testTag = (node.fields["testTag"] as? JsonString)?.value,
            bounds = boundsTextOf(node.fields["bounds"] as JsonObject),
        )
    }

    private fun boundsTextOf(bounds: JsonObject): String {
        val position = "${pointsOf(bounds, "x")},${pointsOf(bounds, "y")}"
        return "$position ${pointsOf(bounds, "width")}x${pointsOf(bounds, "height")}"
    }

    private fun pointsOf(
        bounds: JsonObject,
        field: String,
    ): Int = (bounds.fields[field] as JsonNumber).value.toInt()

    private data class ReportedFinding(
        val problem: String,
        val role: String,
        val testTag: String?,
        val bounds: String,
    )
}
