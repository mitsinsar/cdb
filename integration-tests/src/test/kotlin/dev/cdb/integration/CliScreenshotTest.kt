package dev.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import javax.imageio.ImageIO

private const val SCREENSHOT_FILE = "shot.png"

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
}
