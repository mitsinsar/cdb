package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private val expectedNames =
    listOf(
        DOUBLE_CLICKS_ZERO,
        LONG_PRESSES_ZERO,
        RIGHT_CLICK_TEXT,
        FIRST_ROW_TEXT,
        FIRST_COLUMN_TEXT,
        FIRST_LINE_TEXT,
        DROP_ZONE_TEXT,
    )
private val expectedTags =
    listOf(DOUBLE_TARGET_TAG, LONG_TARGET_TAG, HOVER_TARGET_TAG, ROWS_TAG, COLUMNS_TAG, LINES_TAG, CARD_TAG)

class GestureTargetsTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows every gesture target`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val nodes =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DROP_ZONE_TEXT)
                dumpNodes(app)
            }

        val names = nodes.mapNotNull { node -> node.name }
        val tags = nodes.mapNotNull { node -> node.testTag }
        assertTrue(names.containsAll(expectedNames), "Names in the dump: $names")
        assertTrue(tags.containsAll(expectedTags), "Tags in the dump: $tags")
    }
}
