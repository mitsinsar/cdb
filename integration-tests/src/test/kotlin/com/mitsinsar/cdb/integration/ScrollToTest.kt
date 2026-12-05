@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val SCROLL_PANEL_PROPERTY = "cdb.sample.scrollPanel"
private const val DEEP_BUTTON_TEXT = "Deep button"
private const val NEAR_BUTTON_TEXT = "Near button"
private const val FIRST_PANEL_ROW_TEXT = "Panel row 1"
private const val DEEP_BUTTON_LINE = "cdb-sample: deep button tapped"
private const val SECOND_TAP_CHECK_MS = 1_000L
private const val SCROLL_PANEL_TAG = "scroll-panel"

class ScrollToTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls the deep button into view`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val sight =
            withScrollPanel(sample, cdbHome) { app ->
                val answer = app.sendWithReadAllowance(Command.ScrollTo(byText(DEEP_BUTTON_TEXT), window = null))
                ScrollSight(answer, dumpNodes(app))
            }

        val scrolledTo = successOf(sight.answer) as? CommandResult.ScrolledTo
        assertNotNull(scrolledTo, "Scroll to answered ${sight.answer}")
        assertEquals(DEEP_BUTTON_TEXT, scrolledTo?.node?.name)
        assertTrue((scrolledTo?.steps ?: 0) > 0, "Answered $scrolledTo")
        assertTrue(sight.isShownInPanel(DEEP_BUTTON_TEXT), "The deep button is still outside the panel")
        assertFalse(sight.isShownInPanel(FIRST_PANEL_ROW_TEXT), "The panel still shows its first row")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps the deep button after scrolling it into view`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withScrollPanel(sample, cdbHome) { app ->
            val result = app.sendWithReadAllowance(tapText(DEEP_BUTTON_TEXT))

            val tapped = successOf(result) as? CommandResult.Tapped
            assertNotNull(tapped, "Tap answered $result")
            assertTrue((tapped?.scrolledSteps ?: 0) > 0, "Answered $tapped")
            assertEquals(DEEP_BUTTON_LINE, app.awaitOutputLine(DEEP_BUTTON_LINE))
            assertFalse(hasSecondLine(app), "The deep button was tapped more than once")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `misses the deep button with no scroll`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, hasLine) =
            withScrollPanel(sample, cdbHome) { app ->
                val tap = Command.Tap(byText(DEEP_BUTTON_TEXT), window = null, scrollIntoView = false)
                app.client.send(tap) to awaitCondition(SECOND_TAP_CHECK_MS) { lineCount(app) > 0 }
            }

        val notFound = errorOf(result) as? AgentError.NotFound
        assertEquals(MissingSubject.ELEMENT, notFound?.subject, "Tap answered $result")
        assertFalse(hasLine, "The deep button was tapped")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls zero steps to the near button`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val answer =
            withScrollPanel(sample, cdbHome) { app ->
                app.sendWithReadAllowance(Command.ScrollTo(byText(NEAR_BUTTON_TEXT), window = null))
            }

        val scrolledTo = successOf(answer) as? CommandResult.ScrolledTo
        assertNotNull(scrolledTo, "Scroll to answered $answer")
        assertEquals(NEAR_BUTTON_TEXT, scrolledTo?.node?.name)
        assertEquals(0, scrolledTo?.steps)
    }

    private class ScrollSight(
        val answer: ClientResult,
        val nodes: List<UiNode>,
    ) {
        fun isShownInPanel(name: String): Boolean {
            val panel = nodes.firstOrNull { node -> node.testTag == SCROLL_PANEL_TAG } ?: return false
            return nodes.any { node -> node.name == name && isInside(node.bounds, panel.bounds) }
        }
    }

    private fun hasSecondLine(app: SampleAppProcess): Boolean =
        awaitCondition(SECOND_TAP_CHECK_MS) { lineCount(app) > 1 }

    private fun lineCount(app: SampleAppProcess): Int =
        Files.readAllLines(app.stdoutFile).count { line -> line.startsWith(DEEP_BUTTON_LINE) }

    private fun <T> withScrollPanel(
        sample: SampleAppBuild,
        cdbHome: Path,
        action: (SampleAppProcess) -> T,
    ): T {
        val options = SampleAppOptions(systemProperties = mapOf(SCROLL_PANEL_PROPERTY to "true"))
        return SampleAppProcess.start(sample, cdbHome, options).use { app ->
            app.awaitReady()
            awaitNamedNode(app, NEAR_BUTTON_TEXT)
            action(app)
        }
    }
}
