package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val COUNT_AFTER_TAP = "Count: 1"

class McpMarksTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `numbers a screenshot and taps by number over mcp`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withSearchField(sample, cdbHome) {
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)

                val screenshot = succeeded(mcp.callTool("screenshot", """{"marks":true}"""))
                assertTrue(contentOf(screenshot).any { item -> item.fields["type"] == JsonString("image") })
                assertTrue(textOf(screenshot).contains("\"$INCREMENT_BUTTON_NAME\""), textOf(screenshot))
                val number = markNumberOf(screenshot.fields["structuredContent"] as JsonObject, INCREMENT_BUTTON_NAME)
                succeeded(mcp.callTool("tap", """{"mark":$number}"""))
                succeeded(mcp.callTool("wait", """{"text":"$COUNT_AFTER_TAP"}"""))
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `asserts on a numbered element`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withSearchField(sample, cdbHome) {
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)

                val screenshot = succeeded(mcp.callTool("screenshot", """{"marks":true}"""))
                val number = markNumberOf(screenshot.fields["structuredContent"] as JsonObject, INCREMENT_BUTTON_NAME)
                val asserted = succeeded(mcp.callTool("assert", """{"mark":$number,"enabled":true}"""))

                assertTrue(textOf(asserted).contains("is enabled"), textOf(asserted))
            }
        }
    }
}
