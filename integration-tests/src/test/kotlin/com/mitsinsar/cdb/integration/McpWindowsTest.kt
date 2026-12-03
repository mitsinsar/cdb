package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

class McpWindowsTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists windows through mcp`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val listed =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("windows"))
                }
            }

        assertTrue(textOf(listed).startsWith("0  frame  \"$SAMPLE_WINDOW_TITLE\""), "Result: $listed")
        val structured = listed.fields["structuredContent"] as JsonObject
        assertEquals(1, (structured.fields["windows"] as JsonArray).items.size, "Result: $listed")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `moves a window through mcp`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (moved, lines) =
            withSearchField(sample, cdbHome) {
                openDialog(cdbHome)
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    val arguments = """{"window":"$DIALOG_TITLE","action":"move","x":-19000,"y":-19500}"""
                    succeeded(mcp.callTool("window", arguments)) to windowLinesOf(cdbHome)
                }
            }

        assertTrue(textOf(moved).startsWith("Moved window 1 \"$DIALOG_TITLE\" of "), "Result: $moved")
        assertTrue(lines[1].contains("$OFF_SCREEN_POSITION 300x200"), "Windows: $lines")
    }
}
