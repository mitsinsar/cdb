@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val LATER_ROW_TEXT = "Row 40"
private const val LAST_ROW_TEXT = "Row 50"
private const val MISSING_ROW_TEXT = "Row 99"
private const val LATER_LINE_TEXT = "Line 28"

// Ranked by edit distance to "Row 99", the closest are three of "Row 19", "Row 29", "Row 39" and "Row 49", so "Row 50"
// never is. A step of several wheel notches can carry one of them past without a read in between.
private val rowsSeenOnlyAfterScrolling = setOf("Row 39", "Row 49")

class ScrollUntilTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls the list until the row shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val sight = scrollUntilThenSee(sample, cdbHome, ScrollSearch(LATER_ROW_TEXT, ROWS_TAG, FIRST_ROW_TEXT))

        val scrolledTo = scrolledToOf(sight.answer)
        assertEquals(LATER_ROW_TEXT, scrolledTo.node.name)
        assertTrue(isInside(scrolledTo.node.bounds, sight.containerBounds), "Answered $scrolledTo")
        assertTrue(scrolledTo.steps > 0, "Answered $scrolledTo")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls the list until its last row shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val sight = scrollUntilThenSee(sample, cdbHome, ScrollSearch(LAST_ROW_TEXT, ROWS_TAG, FIRST_ROW_TEXT))

        val scrolledTo = scrolledToOf(sight.answer)
        assertEquals(LAST_ROW_TEXT, scrolledTo.node.name)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers at once when the row already shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val sight = scrollUntilThenSee(sample, cdbHome, ScrollSearch(FIRST_ROW_TEXT, ROWS_TAG, FIRST_ROW_TEXT))

        val scrolledTo = scrolledToOf(sight.answer)
        assertEquals(FIRST_ROW_TEXT, scrolledTo.node.name)
        assertEquals(0, scrolledTo.steps)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls a plain scrolling column until the line shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val sight = scrollUntilThenSee(sample, cdbHome, ScrollSearch(LATER_LINE_TEXT, LINES_TAG, FIRST_LINE_TEXT))

        val scrolledTo = scrolledToOf(sight.answer)
        assertEquals(LATER_LINE_TEXT, scrolledTo.node.name)
        assertTrue(isInside(scrolledTo.node.bounds, sight.containerBounds), "Answered $scrolledTo")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports the end of the list when the row does not exist`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val sight = scrollUntilThenSee(sample, cdbHome, ScrollSearch(MISSING_ROW_TEXT, ROWS_TAG, FIRST_ROW_TEXT))

        val error = ((sight.answer as? ClientResult.Answered)?.outcome as? Response.Outcome.Failure)?.error
        val notFound = error as? AgentError.NotFound
        assertEquals(NotFoundReason.END_OF_SCROLL, notFound?.reason, "Answered ${sight.answer}")
        assertEquals(MissingSubject.ELEMENT, notFound?.subject)
        assertTrue(notFound?.closest.orEmpty().any(rowsSeenOnlyAfterScrolling::contains), "Answered ${sight.answer}")
        assertTrue(sight.isShownInContainer(LAST_ROW_TEXT), "The list stopped before \"$LAST_ROW_TEXT\"")
    }

    private data class ScrollSearch(
        val text: String,
        val containerTag: String,
        val readyText: String,
    )

    private data class ScrollSight(
        val answer: ClientResult,
        val containerBounds: Bounds,
        val nodesAfter: List<UiNode>,
    ) {
        fun isShownInContainer(name: String): Boolean =
            nodesAfter.any { node -> node.name == name && isInside(node.bounds, containerBounds) }
    }

    private fun scrollUntilThenSee(
        sample: SampleAppBuild,
        cdbHome: Path,
        search: ScrollSearch,
    ): ScrollSight =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            awaitNamedNode(app, search.readyText)
            val answer = app.sendWithReadAllowance(scrollUntilOf(search))
            val nodesAfter = dumpNodes(app)
            val container = nodesAfter.first { node -> node.testTag == search.containerTag }
            ScrollSight(answer, container.bounds, nodesAfter)
        }

    private fun scrollUntilOf(search: ScrollSearch): Command.ScrollUntil =
        Command.ScrollUntil(
            target = TapTarget.ByText(search.text, TextMatch.EXACT, index = null),
            container = TapTarget.ByTag(search.containerTag, index = null),
            window = null,
            direction = ScrollDirection.DOWN,
            maxSteps = SCROLL_UNTIL_DEFAULT_MAX_STEPS,
            timeoutMs = SCROLL_UNTIL_DEFAULT_TIMEOUT_MS,
        )

    private fun scrolledToOf(answer: ClientResult): CommandResult.ScrolledTo {
        val result = ((answer as? ClientResult.Answered)?.outcome as? Response.Outcome.Success)?.result
        return result as? CommandResult.ScrolledTo ?: error("Scroll until answered $answer")
    }
}
