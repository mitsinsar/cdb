package dev.cdb.integration

import dev.cdb.cli.client.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ScrollDirection
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val SCROLL_STEPS = 5
private const val WINDOW_SCROLL_STEPS = 1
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
    fun `scrolls at the centre of the window when no container is given`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, FIRST_ROW_TEXT)
                app.client.send(
                    Command.Scroll(container = null, window = null, ScrollDirection.DOWN, WINDOW_SCROLL_STEPS),
                )
            }

        val outcome = (result as? ClientResult.Answered)?.outcome
        val expected = CommandResult.Scrolled(container = null, WINDOW_SCROLL_STEPS)
        assertEquals(Response.Outcome.Success(expected), outcome, "Result: $result")
    }

    private data class ScrolledList(
        val tag: String,
        val itemPrefix: String,
        val direction: ScrollDirection,
    )

    private fun scrollThenAwaitLaterItems(
        sample: SampleAppBuild,
        cdbHome: Path,
        list: ScrolledList,
    ): Boolean =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            awaitNamedNode(app, list.itemPrefix + FIRST_ITEM_NUMBER)
            val shownBefore = shownItemNumbers(dumpNodes(app), list)
            val command =
                Command.Scroll(
                    TapTarget.ByTag(list.tag, index = null),
                    window = null,
                    list.direction,
                    SCROLL_STEPS,
                )
            assertScrolled(app.client.send(command))
            awaitCondition(SCROLLED_TIMEOUT_MS) { showsLaterItems(shownBefore, shownItemNumbers(dumpNodes(app), list)) }
        }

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

    private fun isInside(
        inner: Bounds,
        outer: Bounds,
    ): Boolean =
        inner.x >= outer.x &&
            inner.y >= outer.y &&
            inner.x + inner.width <= outer.x + outer.width &&
            inner.y + inner.height <= outer.y + outer.height

    private fun assertScrolled(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isScrolled = (outcome as? Response.Outcome.Success)?.result is CommandResult.Scrolled
        assertTrue(isScrolled, "Scroll answered $result")
    }
}
