@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.nio.file.Path
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.roundToInt

private const val RED_SQUARE_CENTER_X = 400 + 50
private const val RED_SQUARE_CENTER_Y = 250 + 50
private const val CHANNEL_TOLERANCE = 8
private const val PIXEL_SIZE_TOLERANCE = 1
private const val BUTTON_NAME = "Increment"
private val red = Color(0xFF, 0x00, 0x00)

class ScreenshotTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `captures the red square at its position`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val screenshot = takeScreenshot(sample, cdbHome)

        val pixel = pixelAt(screenshot, RED_SQUARE_CENTER_X, RED_SQUARE_CENTER_Y)
        assertTrue(isNear(pixel, red), "Pixel at the red square's centre is $pixel; method ${screenshot.method}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `prefers an in-process method over screen capture`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val screenshot = takeScreenshot(sample, cdbHome)

        assertNotEquals(CaptureMethod.SCREEN_CAPTURE, screenshot.method)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports closest window titles when no window matches`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                app.client.send(Command.Screenshot(WindowSelector.ByTitle(MISSPELLED_WINDOW_TITLE)))
            }

        val windowMiss = AgentError.NotFound(closest = listOf(SAMPLE_WINDOW_TITLE), subject = MissingSubject.WINDOW)
        val notFound = Response.Outcome.Failure(windowMiss)
        assertEquals(ClientResult.Answered(notFound), result)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `sends the captured window's tree when asked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, BUTTON_NAME)
                app.client.send(Command.Screenshot(window = null, withTree = true))
            }
        val screenshot = checkNotNull(successOf(result) as? CommandResult.ScreenshotResult) { "Answer: $result" }

        val tree = checkNotNull(screenshot.tree) { "Expected a tree with the screenshot" }
        val rootBounds = tree.root.bounds
        assertEquals(0, tree.index)
        assertTrue(flattenNodes(tree.root).any { node -> node.name == BUTTON_NAME }, "No $BUTTON_NAME in $tree")
        assertTrue(isNearSize(screenshot.width, rootBounds.width * screenshot.scale), "Width of $screenshot")
        assertTrue(isNearSize(screenshot.height, rootBounds.height * screenshot.scale), "Height of $screenshot")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `sends no tree unless asked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val screenshot = takeScreenshot(sample, cdbHome)

        assertNull(screenshot.tree)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the screenshot tree feature`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                app.client.send(Command.Info)
            }

        val features = ((successOf(result) as? CommandResult.InfoResult)?.features).orEmpty()
        assertTrue(FEATURE_SCREENSHOT_TREE in features, "Features in info: $features")
    }

    private fun takeScreenshot(
        sample: SampleAppBuild,
        cdbHome: Path,
    ): CommandResult.ScreenshotResult {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                app.client.send(Command.Screenshot(window = null))
            }
        val outcome = (result as? ClientResult.Answered)?.outcome
        val screenshot = (outcome as? Response.Outcome.Success)?.result as? CommandResult.ScreenshotResult
        return checkNotNull(screenshot) { "Expected a screenshot, got $result" }
    }

    private fun pixelAt(
        screenshot: CommandResult.ScreenshotResult,
        windowX: Int,
        windowY: Int,
    ): Color {
        val image = decodePng(screenshot.pngBase64)
        return Color(image.getRGB((windowX * screenshot.scale).toInt(), (windowY * screenshot.scale).toInt()))
    }

    private fun decodePng(pngBase64: String): BufferedImage {
        val bytes = Base64.getDecoder().decode(pngBase64)
        return checkNotNull(ImageIO.read(ByteArrayInputStream(bytes))) { "The screenshot is not a PNG" }
    }

    private fun isNearSize(
        pixels: Int,
        expected: Double,
    ): Boolean = abs(pixels - expected.roundToInt()) <= PIXEL_SIZE_TOLERANCE

    private fun isNear(
        actual: Color,
        expected: Color,
    ): Boolean =
        abs(actual.red - expected.red) <= CHANNEL_TOLERANCE &&
            abs(actual.green - expected.green) <= CHANNEL_TOLERANCE &&
            abs(actual.blue - expected.blue) <= CHANNEL_TOLERANCE
}
