package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val SCROLL_PANEL_PROPERTY = "cdb.sample.scrollPanel"
private const val MERGED_ROW_PROPERTY = "cdb.sample.mergedRow"
private const val MERGED_ROW_FIRST_SEGMENT = "From a link"
private const val MERGED_ROW_NAME = "From a link, GitHub, GitLab or any git"
private const val MERGED_ROW_LINE = "cdb-sample: merged row tapped"
private const val FIRST_PANEL_ROW_TEXT = "Panel row 1"
private const val LAST_PANEL_ROW_TEXT = "Panel row 40"
private const val SCROLL_PANEL_TAG = "scroll-panel"
private const val SCROLLED_TIMEOUT_MS = 10_000L
private const val CHECK_FAILED_EXIT_CODE = 1

class ArgumentShapesTest {
    private val scrollPanel = SampleFeature(SCROLL_PANEL_PROPERTY, FIRST_PANEL_ROW_TEXT)
    private val mergedRow = SampleFeature(MERGED_ROW_PROPERTY, MERGED_ROW_NAME)

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `resizes a window given by position with two numbers`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, lines) =
            withSearchField(sample, cdbHome) {
                openDialog(cdbHome)
                runCli(cdbHome, listOf("window", "resize", "1", "400", "250")) to windowLinesOf(cdbHome)
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.endsWith("to 400x250.\n"), "Stdout: ${result.stdout}")
        assertTrue(lines[1].contains(" 400x250 "), "Windows: $lines")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls the panel at a point`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, hasScrolled) =
            scrollPanel.run(sample, cdbHome) { app ->
                val centre = checkNotNull(panelCentre(app)) { "The sample showed no scroll panel" }
                val scroll = runCli(cdbHome, listOf("scroll", "down", "--at", "${centre.first},${centre.second}"))
                scroll to awaitCondition(SCROLLED_TIMEOUT_MS) { !isShownInPanel(app, FIRST_PANEL_ROW_TEXT) }
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(hasScrolled, "The panel still shows \"$FIRST_PANEL_ROW_TEXT\" after a wheel at its centre")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps a merged row by its first segment`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, line) =
            mergedRow.run(sample, cdbHome) { app ->
                runCli(cdbHome, listOf("tap", MERGED_ROW_FIRST_SEGMENT)) to app.awaitOutputLine(MERGED_ROW_LINE)
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("Matched \"$MERGED_ROW_FIRST_SEGMENT\" to \""), "Stderr: ${result.stderr}")
        assertEquals(MERGED_ROW_LINE, line)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds a scrolled-out element with a hint`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            scrollPanel.run(sample, cdbHome) {
                runCli(cdbHome, listOf("find", LAST_PANEL_ROW_TEXT))
            }

        val hint = "1 match is scrolled out of view; bring one in with cdb scroll --to \"$LAST_PANEL_ROW_TEXT\""
        assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stdout: ${result.stdout}")
        assertTrue(result.stderr.contains(hint), "Stderr: ${result.stderr}")
    }

    private fun isShownInPanel(
        app: SampleAppProcess,
        name: String,
    ): Boolean {
        val nodes = dumpNodes(app)
        val panel = nodes.firstOrNull { node -> node.testTag == SCROLL_PANEL_TAG } ?: return false
        return nodes.any { node -> node.name == name && isInside(node.bounds, panel.bounds) }
    }

    private fun panelCentre(app: SampleAppProcess): Pair<Int, Int>? {
        val panel = dumpNodes(app).firstOrNull { node -> node.testTag == SCROLL_PANEL_TAG } ?: return null
        val centre = panel.bounds.center
        return centre.x.toInt() to centre.y.toInt()
    }

    private class SampleFeature(
        val property: String,
        val readyText: String,
    ) {
        fun <T> run(
            sample: SampleAppBuild,
            cdbHome: Path,
            action: (SampleAppProcess) -> T,
        ): T {
            val options = SampleAppOptions(systemProperties = mapOf(property to "true"))
            return SampleAppProcess.start(sample, cdbHome, options).use { app ->
                app.awaitReady()
                awaitNamedNode(app, readyText)
                action(app)
            }
        }
    }
}
