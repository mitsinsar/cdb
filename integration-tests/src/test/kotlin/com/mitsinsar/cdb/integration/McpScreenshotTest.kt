package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

class McpScreenshotTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers a crop of the card`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val answer =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("screenshot", """{"tag":"$CARD_TAG"}"""))
                }
            }

        val images = contentOf(answer).filter { item -> item.fields["type"] == JsonString("image") }
        val structured = answer.fields["structuredContent"] as JsonObject
        val element = structured.fields["element"] as JsonObject
        assertEquals(1, images.size)
        assertEquals(JsonString(CARD_TAG), element.fields["testTag"])
        assertEquals(JsonNumber(0.0), structured.fields["window"])
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `compares a screenshot with a baseline written a moment before`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val baseline = outputFolder.resolve("baseline.png")
        val current = outputFolder.resolve("current.png")

        val answer =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("screenshot", """{"output":${jsonTextOf(baseline)}}"""))
                    succeeded(
                        mcp.callTool(
                            "screenshot",
                            """{"output":${jsonTextOf(current)},"compare":${jsonTextOf(baseline)}}""",
                        ),
                    )
                }
            }

        val compare = (answer.fields["structuredContent"] as JsonObject).fields["compare"] as JsonObject
        assertEquals(JsonBoolean(true), compare.fields["matches"], "Compare: $compare")
    }
}
