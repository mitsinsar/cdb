package dev.cdb.integration

import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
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
}
