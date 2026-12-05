@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val SCROLL_STEPS = 5
private const val FAR_STEPS = 20
private const val SCROLLED_TIMEOUT_MS = 10_000L
private const val FIRST_ITEM_NUMBER = 1
private const val ROW_PREFIX = "Row "
private const val COLUMN_PREFIX = "Column "

class ScrollTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows later rows when the list is scrolled down`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val list = ScrolledList(ROWS_TAG, ROW_PREFIX, ScrollDirection.DOWN)

        val hasScrolled = scrollThenAwaitLaterItems(sample, cdbHome, list)

        assertTrue(
            hasScrolled,
            "The list still showed \"$FIRST_ROW_TEXT\", or no row past those shown before, after scrolling",
        )
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows later columns when the row is scrolled right`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val list = ScrolledList(COLUMNS_TAG, COLUMN_PREFIX, ScrollDirection.RIGHT)

        val hasScrolled = scrollThenAwaitLaterItems(sample, cdbHome, list)

        assertTrue(
            hasScrolled,
            "The row still showed \"$FIRST_COLUMN_TEXT\", or no column past those shown before, after scrolling",
        )
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `scrolls the list under the centre of the window when no container is given`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val list = ScrolledList(ROWS_TAG, ROW_PREFIX, ScrollDirection.DOWN)

        val observation = scrollThenObserve(sample, cdbHome, ListScroll(list, container = null))

        val outcome = (observation.answer as? ClientResult.Answered)?.outcome
        val expected = CommandResult.Scrolled(container = null, SCROLL_STEPS)
        assertEquals(Response.Outcome.Success(expected), outcome, "Result: ${observation.answer}")
        assertTrue(observation.hasShownLaterItems, "The list under the window's centre did not scroll")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps showing only rows the list places after scrolling down then up`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val rows = TapTarget.ByTag(ROWS_TAG, index = null)
        val farDown = Command.Scroll(rows, window = null, ScrollDirection.DOWN, FAR_STEPS)
        val backUp = Command.Scroll(rows, window = null, ScrollDirection.UP, SCROLL_STEPS)

        val nodes =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, FIRST_ROW_TEXT)
                assertScrolled(app.sendWithReadAllowance(farDown))
                assertScrolled(app.sendWithReadAllowance(backUp))
                dumpNodes(app)
            }

        val container = nodes.first { node -> node.testTag == ROWS_TAG }
        val showingUnplaced =
            rowsOf(nodes).filter { row -> isShowing(row) && !overlaps(row.bounds, container.bounds) }
        assertEquals(emptyList<UiNode>(), showingUnplaced, "Showing rows outside ${container.bounds}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists a line its column does not show as not showing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val lastLine =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, FIRST_LINE_TEXT)
                dumpNodes(app).firstOrNull { node -> node.name == LAST_LINE_TEXT }
            }

        assertEquals(false, lastLine?.let(::isShowing), "Line: $lastLine")
    }

    private data class ScrolledList(
        val tag: String,
        val itemPrefix: String,
        val direction: ScrollDirection,
    )

    private data class ListScroll(
        val list: ScrolledList,
        val container: TapTarget?,
    )

    private data class ScrollObservation(
        val answer: ClientResult,
        val hasShownLaterItems: Boolean,
    )

    private fun scrollThenAwaitLaterItems(
        sample: SampleAppBuild,
        cdbHome: Path,
        list: ScrolledList,
    ): Boolean {
        val scroll = ListScroll(list, TapTarget.ByTag(list.tag, index = null))
        val observation = scrollThenObserve(sample, cdbHome, scroll)
        assertScrolled(observation.answer)
        return observation.hasShownLaterItems
    }

    private fun scrollThenObserve(
        sample: SampleAppBuild,
        cdbHome: Path,
        scroll: ListScroll,
    ): ScrollObservation =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            val list = scroll.list
            awaitNamedNode(app, list.itemPrefix + FIRST_ITEM_NUMBER)
            val shownBefore = shownItemNumbers(dumpNodes(app), list)
            val command = Command.Scroll(scroll.container, window = null, list.direction, SCROLL_STEPS)
            val answer = app.sendWithReadAllowance(command)
            val hasShownLaterItems =
                awaitCondition(SCROLLED_TIMEOUT_MS) {
                    showsLaterItems(shownBefore, shownItemNumbers(dumpNodes(app), list))
                }
            ScrollObservation(answer, hasShownLaterItems)
        }

    private fun isShowing(node: UiNode): Boolean = NodeState.SHOWING in node.states

    private fun rowsOf(nodes: List<UiNode>): List<UiNode> =
        nodes.filter { node -> itemNumberOf(node.name, ROW_PREFIX) != null }

    private fun overlaps(
        inner: Bounds,
        outer: Bounds,
    ): Boolean = inner.y + inner.height > outer.y && inner.y < outer.y + outer.height

    private fun showsLaterItems(
        shownBefore: List<Int>,
        shownAfter: List<Int>,
    ): Boolean {
        val lastShownBefore = shownBefore.maxOrNull() ?: FIRST_ITEM_NUMBER
        return FIRST_ITEM_NUMBER !in shownAfter && shownAfter.any { number -> number > lastShownBefore }
    }

    private fun shownItemNumbers(
        nodes: List<UiNode>,
        list: ScrolledList,
    ): List<Int> {
        val container = nodes.firstOrNull { node -> node.testTag == list.tag } ?: return emptyList()
        return nodes
            .filter { node -> isInside(node.bounds, container.bounds) }
            .mapNotNull { node -> itemNumberOf(node.name, list.itemPrefix) }
    }

    private fun itemNumberOf(
        name: String?,
        itemPrefix: String,
    ): Int? {
        if (name == null || !name.startsWith(itemPrefix)) return null
        return name.removePrefix(itemPrefix).toIntOrNull()
    }

    private fun assertScrolled(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isScrolled = (outcome as? Response.Outcome.Success)?.result is CommandResult.Scrolled
        assertTrue(isScrolled, "Scroll answered $result")
    }
}
