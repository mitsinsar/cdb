package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonNumber
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

private const val SAMPLE_WINDOW_WIDTH = 900
private const val SAMPLE_WINDOW_HEIGHT = 400
private const val FIRST_FRAME_FILE = "frame-00001.png"

class CliRecordTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `records a gif of the window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val gif = outputFolder.resolve("demo.gif")

        val result =
            withSearchField(sample, cdbHome) {
                runCli(cdbHome, listOf("record", "-o", gif.toString(), "--timeout", "2s"))
            }

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        ImageIO.createImageInputStream(gif.toFile()).use { input ->
            reader.input = input
            assertTrue(reader.getNumImages(true) >= 1)
            assertEquals(SAMPLE_WINDOW_WIDTH, reader.getWidth(0))
            assertEquals(SAMPLE_WINDOW_HEIGHT, reader.getHeight(0))
        }
        reader.dispose()
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `records png frames`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val frames = outputFolder.resolve("out")

        val (recorded, screenshot) =
            withSearchField(sample, cdbHome) {
                val recorded = runCli(cdbHome, listOf("record", "--frames", frames.toString(), "--timeout", "1s"))
                val shot = outputFolder.resolve("shot.png").toString()
                recorded to parseObject(runCli(cdbHome, listOf("screenshot", "--json", "-o", shot)).stdout.trim())
            }

        assertEquals(0, recorded.statusCode, "Stderr: ${recorded.stderr}")
        val firstFrame = frames.resolve(FIRST_FRAME_FILE)
        assertTrue(Files.exists(firstFrame), "No $FIRST_FRAME_FILE in $frames")
        val image = ImageIO.read(firstFrame.toFile())
        assertEquals((screenshot.fields["width"] as JsonNumber).value.toInt(), image.width)
        assertEquals((screenshot.fields["height"] as JsonNumber).value.toInt(), image.height)
    }
}
