package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonNumber
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.math.abs

private const val SCREENSHOT_FILE = "shot.png"
private const val CARD_FILE = "card.png"
private const val ALL_WINDOWS_FILE = "all.png"
private const val CARD_SIZE_POINTS = 40.0
private const val PIXEL_TOLERANCE = 1.0
private const val RGB_MASK = 0xFFFFFF
private const val MAGENTA_RGB = 0xFF00FF

class CliScreenshotTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `writes a png file and prints its path`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val output = outputFolder.resolve(SCREENSHOT_FILE)

        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                runCli(cdbHome, listOf("screenshot", "-o", output.toString()))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals(output.toAbsolutePath().normalize().toString(), result.stdout.trim())
        assertNotNull(ImageIO.read(output.toFile()), "$output is not a readable PNG")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `saves a crop of the card`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val output = outputFolder.resolve(CARD_FILE)

        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DROP_ZONE_TEXT)
                runCli(cdbHome, listOf("screenshot", "--tag", CARD_TAG, "-o", output.toString(), "--json"))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        val scale = (parseObject(result.stdout.trim()).fields["scale"] as JsonNumber).value
        val image = ImageIO.read(output.toFile())
        assertTrue(abs(image.width - CARD_SIZE_POINTS * scale) <= PIXEL_TOLERANCE, "Width ${image.width}")
        assertTrue(abs(image.height - CARD_SIZE_POINTS * scale) <= PIXEL_TOLERANCE, "Height ${image.height}")
        assertEquals(MAGENTA_RGB, image.getRGB(image.width / 2, image.height / 2) and RGB_MASK)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `saves every window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val output = outputFolder.resolve(ALL_WINDOWS_FILE)

        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                openDialog(cdbHome)
                runCli(cdbHome, listOf("screenshot", "--all-windows", "-o", output.toString()))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        listOf("all-0.png", "all-1.png").forEach { name ->
            assertNotNull(ImageIO.read(outputFolder.resolve(name).toFile()), "$name is not a readable PNG")
        }
    }
}
