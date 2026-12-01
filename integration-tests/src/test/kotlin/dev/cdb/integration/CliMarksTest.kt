package dev.cdb.integration

import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.awt.image.BufferedImage
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.math.floor
import kotlin.math.roundToInt

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val COUNT_BEFORE_TAP = "Count: 0"
private const val COUNT_AFTER_TAP = "Count: 1"
private const val ROW_BELOW_THE_LIST = "Line 30"
private const val TYPED_TEXT = "hello"
private const val CHECK_FAILED_EXIT_CODE = 1
private const val BAD_USAGE_EXIT_CODE = 2

class CliMarksTest {
    private val incrementName = JsonString(INCREMENT_BUTTON_NAME)

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `numbers the window's elements on the picture`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val plain = outputFolder.resolve("plain.png")
        val marked = outputFolder.resolve("marked.png")

        val json =
            withSearchField(sample, cdbHome) {
                runCli(cdbHome, listOf("screenshot", "-o", plain.toString()))
                numberedScreenshot(cdbHome, marked)
            }

        val increment = numberedElementsOf(json).single { mark -> mark.fields["name"] == incrementName }
        val edge = leftEdgeMiddleOf(increment, scaleOf(json))
        assertNotEquals(pixelAt(plain, edge), pixelAt(marked, edge))
        assertTrue(numberedElementsOf(json).none { mark -> mark.fields["name"] == JsonString(ROW_BELOW_THE_LIST) })
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps a numbered element`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val found =
            withSearchField(sample, cdbHome) {
                val shot = numberedScreenshot(cdbHome, outputFolder.resolve("shot.png"))
                runCli(cdbHome, listOf("tap", "--mark", markNumberOf(shot, INCREMENT_BUTTON_NAME).toString()))
                runCli(cdbHome, listOf("wait", COUNT_AFTER_TAP))
                runCli(cdbHome, listOf("find", COUNT_AFTER_TAP))
            }

        assertEquals(0, found.statusCode, "Stderr: ${found.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a number whose element changed`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val (refused, found) =
            withSearchField(sample, cdbHome) {
                val shot = numberedScreenshot(cdbHome, outputFolder.resolve("shot.png"))
                val number = markNumberOf(shot, COUNT_BEFORE_TAP)
                runCli(cdbHome, listOf("tap", INCREMENT_BUTTON_NAME))
                runCli(cdbHome, listOf("wait", COUNT_AFTER_TAP))
                runCli(cdbHome, listOf("tap", "--mark", number.toString())) to
                    runCli(cdbHome, listOf("find", COUNT_AFTER_TAP))
            }

        assertEquals(CHECK_FAILED_EXIT_CODE, refused.statusCode, "Stderr: ${refused.stderr}")
        assertTrue(refused.stderr.contains("\"$COUNT_AFTER_TAP\""), "Stderr: ${refused.stderr}")
        assertEquals(0, found.statusCode, "Stderr: ${found.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a number before any numbered screenshot`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withSearchField(sample, cdbHome) { runCli(cdbHome, listOf("tap", "--mark", "1")) }

        assertEquals(BAD_USAGE_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.startsWith("There are no numbered elements"), "Stderr: ${result.stderr}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types into a numbered field`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val value =
            withSearchField(sample, cdbHome) { app ->
                val shot = numberedScreenshot(cdbHome, outputFolder.resolve("shot.png"))
                val number = markNumberOf(shot, SEARCH_FIELD_NAME)
                runCli(cdbHome, listOf("type", TYPED_TEXT, "--into-mark", number.toString()))
                awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT)
                runCli(cdbHome, listOf("find", SEARCH_FIELD_NAME, "--value"))
            }

        assertEquals("$TYPED_TEXT\n", value.stdout)
    }

    private fun numberedScreenshot(
        cdbHome: Path,
        output: Path,
    ): JsonObject {
        val result = runCli(cdbHome, listOf("screenshot", "--marks", "--json", "-o", output.toString()))
        check(result.statusCode == 0) { "screenshot --marks failed: ${result.stderr}" }
        return parseObject(result.stdout.trim())
    }

    private fun scaleOf(json: JsonObject): Double = (json.fields["scale"] as JsonNumber).value

    private fun leftEdgeMiddleOf(
        mark: JsonObject,
        scale: Double,
    ): Pair<Int, Int> {
        val bounds = mark.fields["bounds"] as JsonObject
        val left = floor(numberOf(bounds, "x") * scale).toInt()
        val middle = ((numberOf(bounds, "y") + numberOf(bounds, "height") / 2) * scale).roundToInt()
        return left to middle
    }

    private fun numberOf(
        json: JsonObject,
        field: String,
    ): Double = (json.fields[field] as JsonNumber).value

    private fun pixelAt(
        file: Path,
        point: Pair<Int, Int>,
    ): Int {
        val image: BufferedImage = ImageIO.read(file.toFile())
        return image.getRGB(point.first, point.second)
    }
}
