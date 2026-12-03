package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.CLI_COMPARE_OPTION_NAMES
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.util.BitSet

class ComparePrinterTest {
    private val shot = Path.of("/abs/cdb-screenshot.png")
    private val baseline = Path.of("/abs/baseline.png")
    private val diff = Path.of("/abs/cdb-screenshot-diff.png")
    private val result = CommandResult.ScreenshotResult("", 1800, 800, 2.0, CaptureMethod.SKIKO_SNAPSHOT)
    private val settings = CompareSettings(baseline, null, 8, 0.0, emptyList(), emptyList(), CLI_COMPARE_OPTION_NAMES)
    private val comparison = PixelComparison.Compared(1_438_000, 2_000, 3_822, BitSet(), BitSet())

    @Test
    fun `says how many pixels differ`() {
        val text = comparedText(comparedWith(CompareOutcome.Differed(comparison, diff, ByteArray(0))))

        val expected =
            "/abs/cdb-screenshot.png differs from /abs/baseline.png: 3822 of 1438000 pixels differ (0.27%), " +
                "more than the tolerance of 0%. Difference: /abs/cdb-screenshot-diff.png"
        assertEquals(expected, text)
    }

    @Test
    fun `shows enough digits to tell the share from the tolerance`() {
        val justOver = PixelComparison.Compared(10_000_000, 0, 50_004, BitSet(), BitSet())
        val compared =
            ComparedScreenshot(
                shot,
                result,
                settings.copy(tolerance = 0.005),
                CompareOutcome.Differed(justOver, diff, ByteArray(0)),
            )

        val text = comparedText(compared)

        assertTrue(text.contains("50004 of 10000000 pixels differ (0.50004%), more than the tolerance of 0.5%."), text)
    }

    @Test
    fun `says the sizes do not match and the scale`() {
        val text = comparedText(comparedWith(CompareOutcome.SizeMismatch(PixelComparison.SizeMismatch(900, 400))))

        val expected =
            "/abs/cdb-screenshot.png is 1800x800 pixels and /abs/baseline.png is 900x400, " +
                "so they cannot be compared. This screenshot is at scale 2: " +
                "take the baseline with the same window size on a display of the same scale."
        assertEquals(expected, text)
    }

    @Test
    fun `writes the compare object`() {
        val json = comparedScreenshotJson(comparedWith(CompareOutcome.Differed(comparison, diff, ByteArray(0))))

        val expected =
            JsonObject(
                mapOf(
                    "baseline" to JsonString("/abs/baseline.png"),
                    "matches" to JsonBoolean(false),
                    "baselineWidth" to JsonNumber(1800.0),
                    "baselineHeight" to JsonNumber(800.0),
                    "comparedPixels" to JsonNumber(1_438_000.0),
                    "maskedPixels" to JsonNumber(2_000.0),
                    "differentPixels" to JsonNumber(3_822.0),
                    "differentRatio" to JsonNumber(3_822.0 / 1_438_000),
                    "threshold" to JsonNumber(8.0),
                    "tolerance" to JsonNumber(0.0),
                    "diffPath" to JsonString("/abs/cdb-screenshot-diff.png"),
                ),
            )
        assertEquals(expected.toJsonText(), (json.fields["compare"] as JsonObject).toJsonText())
        assertEquals(JsonString("/abs/cdb-screenshot.png"), json.fields["path"])
    }

    @Test
    fun `writes nulls for a size mismatch`() {
        val json =
            comparedScreenshotJson(comparedWith(CompareOutcome.SizeMismatch(PixelComparison.SizeMismatch(900, 400))))

        val compare = json.fields["compare"] as JsonObject
        val nullFields = listOf("comparedPixels", "maskedPixels", "differentPixels", "differentRatio", "diffPath")
        assertEquals(List(nullFields.size) { JsonNull }, nullFields.map { field -> compare.fields[field] })
        assertEquals(JsonNumber(900.0), compare.fields["baselineWidth"])
    }

    private fun comparedWith(outcome: CompareOutcome.Finished): ComparedScreenshot =
        ComparedScreenshot(shot, result, settings, outcome)
}
