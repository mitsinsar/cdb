package dev.cdb.integration

import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

private const val LEAST_FRAMES_WITH_A_TAP = 2.0

// The recording takes a frame every 100 ms; a quiet second after the tap lets it capture the change before stop.
private const val QUIET_AFTER_TAP_MS = 1_000

class McpRecordTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `records while a tap runs`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val gif = outputFolder.resolve("flow.gif")

        val stopped =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("record", """{"action":"start","output":"$gif"}"""))
                    succeeded(mcp.callTool("tap", """{"text":"Increment"}"""))
                    succeeded(mcp.callTool("wait", """{"text":"Count: 1"}"""))
                    succeeded(mcp.callTool("wait", """{"idle":true,"quietForMs":$QUIET_AFTER_TAP_MS}"""))
                    succeeded(mcp.callTool("record", """{"action":"stop"}"""))
                }
            }

        val frames = (stopped.fields["structuredContent"] as JsonObject).fields["frames"] as JsonNumber
        assertTrue(frames.value >= LEAST_FRAMES_WITH_A_TAP, "Frames: ${frames.value}")
        assertTrue(Files.isRegularFile(gif), "No file at $gif")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finishes a recording when the session ends`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val gif = outputFolder.resolve("flow.gif")

        val exitCode =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("record", """{"action":"start","output":"$gif"}"""))
                    mcp.closeInput()
                    mcp.awaitExitCode()
                }
            }

        assertEquals(0, exitCode)
        assertNotNull(ImageIO.read(gif.toFile()), "$gif is not a readable GIF")
    }
}
