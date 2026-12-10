package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

private const val LEAST_FRAMES_WITH_A_TAP = 2.0

class McpRecordTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `records while a tap runs`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val frames = Files.createDirectory(outputFolder.resolve("frames"))

        val stopped =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("record", """{"action":"start","frames":${jsonTextOf(frames)}}"""))
                    succeeded(mcp.callTool("tap", """{"text":"Increment"}"""))
                    succeeded(mcp.callTool("wait", """{"text":"Count: 1"}"""))
                    assertTrue(awaitCondition(MCP_ANSWER_TIMEOUT_MS) { hasAFrame(frames) }, "No frame in $frames")
                    succeeded(mcp.callTool("record", """{"action":"stop"}"""))
                }
            }

        val frameCount = (stopped.fields["structuredContent"] as JsonObject).fields["frames"] as JsonNumber
        assertTrue(frameCount.value >= LEAST_FRAMES_WITH_A_TAP, "Frames: ${frameCount.value}")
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
                    succeeded(mcp.callTool("record", """{"action":"start","output":${jsonTextOf(gif)}}"""))
                    mcp.closeInput()
                    mcp.awaitExitCode()
                }
            }

        assertEquals(0, exitCode)
        assertNotNull(ImageIO.read(gif.toFile()), "$gif is not a readable GIF")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finishes a recording when the session is terminated`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        assumeTrue(
            ProcessHandle.current().supportsNormalTermination(),
            "This system cannot ask a process to stop, so no shutdown hook runs",
        )
        val gif = outputFolder.resolve("flow.gif")

        withSearchField(sample, cdbHome) {
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)
                succeeded(mcp.callTool("record", """{"action":"start","output":${jsonTextOf(gif)}}"""))
                mcp.terminate()
                mcp.awaitExitCode()
            }
        }

        assertNotNull(ImageIO.read(gif.toFile()), "$gif is not a readable GIF")
    }

    // A frame is written only once the next one differs, so a file here shows the tap's change was captured.
    private fun hasAFrame(frames: Path): Boolean = Files.list(frames).use { files -> files.findAny().isPresent }
}
