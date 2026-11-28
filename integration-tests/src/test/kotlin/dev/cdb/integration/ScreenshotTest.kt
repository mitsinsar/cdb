package dev.cdb.integration

import dev.cdb.cli.client.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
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

private const val RED_SQUARE_CENTER_X = 400 + 50
private const val RED_SQUARE_CENTER_Y = 250 + 50
private const val CHANNEL_TOLERANCE = 8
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

    private fun isNear(
        actual: Color,
        expected: Color,
    ): Boolean =
        abs(actual.red - expected.red) <= CHANNEL_TOLERANCE &&
            abs(actual.green - expected.green) <= CHANNEL_TOLERANCE &&
            abs(actual.blue - expected.blue) <= CHANNEL_TOLERANCE
}
