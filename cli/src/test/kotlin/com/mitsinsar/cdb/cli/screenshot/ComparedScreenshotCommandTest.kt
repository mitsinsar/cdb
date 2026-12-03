package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.request.Command
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path

class ComparedScreenshotCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val harness by lazy { ScreenshotCommandHarness(home) }

    @Test
    fun `exits one when the screenshot differs`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage())
        val output = outputFolder.resolve("shot.png")

        val run = harness.runWithTree(listOf("screenshot", "--compare", baseline.toString(), "-o", output.toString()))

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("", run.result.stdout)
        assertTrue(run.result.stderr.contains("differs from $baseline"), "Stderr: ${run.result.stderr}")
        assertTrue(Files.exists(outputFolder.resolve("shot-diff.png")))
    }

    @Test
    fun `prints json and exits one when it differs`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage())
        val output = outputFolder.resolve("shot.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--json", "--compare", baseline.toString(), "-o", output))

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val json = (parseJson(run.result.stdout.trim()) as JsonParseResult.Parsed).value as JsonObject
        val compare = json.fields["compare"] as JsonObject
        assertEquals(JsonBoolean(false), compare.fields["matches"])
        assertEquals(JsonNumber(20_000.0), compare.fields["differentPixels"])
    }

    @Test
    fun `refuses marks with compare`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage())

        val run = harness.runWithTree(listOf("screenshot", "--marks", "--compare", baseline.toString()))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("cannot be compared with a baseline"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses tolerance without compare`() {
        writePortFile(home, NOTES)

        val run = harness.runWithTree(listOf("screenshot", "--tolerance", "1%"))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--tolerance needs --compare."), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses a missing baseline before capturing`() {
        writePortFile(home, NOTES)
        val baseline = outputFolder.resolve("baseline.png")

        val run = harness.runWithTree(listOf("screenshot", "--compare", baseline.toString()))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "The baseline $baseline does not exist. Save one first with cdb screenshot -o $baseline.\n"
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses an output that is the baseline`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage())
        val sameFile = outputFolder.resolve(".").resolve("baseline.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--compare", baseline.toString(), "-o", sameFile))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "The screenshot would be written over the baseline $baseline, so it would always match. " +
                "Write it to another file with -o, such as -o current.png.\n"
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
        assertEquals(pngBytesOf(redImage()).toList(), Files.readAllBytes(baseline).toList())
    }

    @Test
    fun `refuses the default output as the baseline`() {
        writePortFile(home, NOTES)

        val run = harness.runWithTree(listOf("screenshot", "--compare", ScreenshotText.DEFAULT_OUTPUT_FILE))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("would be written over the baseline"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses a difference image that is the baseline`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--compare", baseline, "--diff", baseline, "-o", output))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "The difference image would be written over the baseline $baseline. " +
                "Give another file with --diff, such as --diff diff.png.\n"
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses a difference image that is the output`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--compare", baseline, "--diff", output, "-o", output))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "The difference image would be written over the screenshot $output, so the screenshot would be lost. " +
                "Give another file with --diff or -o, such as --diff diff.png.\n"
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `asks for the tree only for mask tags`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()
        val taggedTree = sampleWindow(listOf(sampleElement("Save").copy(testTag = "save")))

        val tagged =
            harness.runWithTree(
                listOf("screenshot", "--compare", baseline, "--mask-tag", "save", "-o", output),
                screenshot = markedScreenshotOf(taggedTree),
            )
        val untagged = harness.runWithTree(listOf("screenshot", "--compare", baseline, "-o", output))

        assertEquals(listOf(Command.Screenshot(null, withTree = true)), tagged.sent)
        assertEquals(listOf(Command.Screenshot(null, withTree = false)), untagged.sent)
    }

    @Test
    fun `refuses a mask tag no element has`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--compare", baseline, "--mask-tag", "clock", "-o", output))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "No element in window 0 of Notes has the test tag \"clock\", so it cannot be masked. " +
                "Run cdb dump --compact to see the tags.\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `says the tree was cut short when a mask tag is not in the part read`() {
        writePortFile(home, NOTES)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()
        val partial = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))).copy(isTreeComplete = false)

        val run =
            harness.runWithTree(
                listOf("screenshot", "--compare", baseline, "--mask-tag", "clock", "-o", output),
                screenshot = partial,
            )

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "No element with the test tag \"clock\" was found in window 0 of Notes, but the tree was too large " +
                "or the app too busy to read it all in time, so it may be there. " +
                "Try again, or mask its area with --mask x,y,width,height.\n"
        assertEquals(expected, run.result.stderr)
    }

    private fun redImage(): BufferedImage {
        val image = BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(0, 0, 200, 100, IntArray(200 * 100) { 0xFFFF0000.toInt() }, 0, 200)
        return image
    }

    private fun writeBaseline(image: BufferedImage): Path =
        Files.write(outputFolder.resolve("baseline.png"), pngBytesOf(image)).toAbsolutePath().normalize()
}
