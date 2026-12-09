package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.assumePosixFileSystem
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.COMMAND_FIND
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

private val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

class ScreenshotCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val harness by lazy { ScreenshotCommandHarness(home) }

    @Test
    fun `writes the decoded png and prints its absolute path`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png")

        val result =
            harness.run(listOf("screenshot", "-o", output.toString())) {
                harness.answered(harness.screenshotOf(pngBytes))
            }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(output.toAbsolutePath().normalize().toString() + "\n", result.stdout)
        assertArrayEquals(pngBytes, Files.readAllBytes(output))
        assertEquals("", result.stderr)
    }

    @Test
    fun `overwrites an existing file`() {
        writePortFile(home, NOTES)
        val output = Files.write(outputFolder.resolve("shot.png"), byteArrayOf(1, 2, 3))

        harness.run(listOf("screenshot", "-o", output.toString())) { harness.answered(harness.screenshotOf(pngBytes)) }

        assertArrayEquals(pngBytes, Files.readAllBytes(output))
    }

    @Test
    fun `sends the window to capture`() {
        writePortFile(home, NOTES)
        val sent = mutableListOf<Command>()
        val output = outputFolder.resolve("shot.png").toString()

        harness.run(listOf("screenshot", "-o", output, "-w", "Main")) { command ->
            harness.answered(harness.screenshotOf(pngBytes)).also { sent.add(command) }
        }

        assertEquals(listOf(Command.Screenshot(WindowSelector.ByTitle("Main"))), sent)
    }

    @Test
    fun `prints json without the image when json is asked`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png")
        val screenshot = harness.screenshotOf(pngBytes)

        val result =
            harness.run(
                listOf("screenshot", "--json", "-o", output.toString()),
            ) { harness.answered(screenshot) }

        val absolute = output.toAbsolutePath().normalize()
        assertEquals(savedScreenshotJson(absolute, screenshot).toJsonText() + "\n", result.stdout)
    }

    @Test
    fun `warns on stderr when the screen was captured`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png").toString()
        val screenshot = harness.screenshotOf(pngBytes, CaptureMethod.SCREEN_CAPTURE)

        val result = harness.run(listOf("screenshot", "-o", output)) { harness.answered(screenshot) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertTrue(result.stderr.contains("Screen Recording"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `prints no screen capture warning when the capture method is unknown`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png").toString()
        val screenshot = harness.screenshotOf(pngBytes, CaptureMethod.UNKNOWN)

        val result = harness.run(listOf("screenshot", "-o", output)) { harness.answered(screenshot) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("", result.stderr)
    }

    @Test
    fun `exits two without asking the app when the output folder does not exist`() {
        writePortFile(home, NOTES)
        val sent = mutableListOf<Command>()
        val output = outputFolder.resolve("missing").resolve("shot.png").toString()

        val result =
            harness.run(listOf("screenshot", "-o", output)) { command ->
                harness.answered(harness.screenshotOf(pngBytes)).also { sent.add(command) }
            }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("does not exist"), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `exits two without asking the app when the output is a folder`() {
        writePortFile(home, NOTES)
        val sent = mutableListOf<Command>()

        val result =
            harness.run(listOf("screenshot", "-o", outputFolder.toString())) { command ->
                harness.answered(harness.screenshotOf(pngBytes)).also { sent.add(command) }
            }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("$outputFolder is a folder"), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `exits two naming the path and the cause when the file cannot be written`() {
        assumePosixFileSystem()
        writePortFile(home, NOTES)
        val readOnlyFolder = Files.createDirectory(outputFolder.resolve("read-only"))
        Files.setPosixFilePermissions(readOnlyFolder, PosixFilePermissions.fromString("r-xr-xr-x"))
        val output = readOnlyFolder.resolve("shot.png")

        val result =
            harness.run(listOf("screenshot", "-o", output.toString())) {
                harness.answered(harness.screenshotOf(pngBytes))
            }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        val expected = "Could not write the screenshot to ${output.toAbsolutePath().normalize()}: AccessDeniedException"
        assertTrue(result.stderr.startsWith(expected), "Stderr: ${result.stderr}")
    }

    @Test
    fun `names the absolute path when a relative output cannot be written`() {
        assumePosixFileSystem()
        writePortFile(home, NOTES)
        val readOnlyFolder = Files.createDirectory(outputFolder.resolve("read-only"))
        Files.setPosixFilePermissions(readOnlyFolder, PosixFilePermissions.fromString("r-xr-xr-x"))
        val output = readOnlyFolder.resolve("shot.png")
        val relativeOutput = Path.of("").toAbsolutePath().relativize(output)

        val result =
            harness.run(listOf("screenshot", "-o", relativeOutput.toString())) {
                harness.answered(harness.screenshotOf(pngBytes))
            }

        val expected = "Could not write the screenshot to ${output.toAbsolutePath().normalize()}: "
        assertTrue(result.stderr.startsWith(expected), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits four when the image is not valid base64`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png")
        val broken = harness.screenshotOf(pngBytes).copy(pngBase64 = "not base64!")

        val result = harness.run(listOf("screenshot", "-o", output.toString())) { harness.answered(broken) }

        assertEquals(ExitCode.AGENT_ERROR.value, result.statusCode)
        assertEquals(false, Files.exists(output))
    }

    @Test
    fun `describes the default window as the first showing one`() {
        val result = harness.run(listOf("screenshot", "--help")) { harness.answered(harness.screenshotOf(pngBytes)) }

        assertTrue(result.stdout.contains("first showing window"), "Help: ${result.stdout}")
        assertFalse(result.stdout.contains("All windows"), "Help: ${result.stdout}")
    }

    @Test
    fun `asks for no tree without marks`() {
        writePortFile(home, NOTES)
        val sent = mutableListOf<Command>()
        val output = outputFolder.resolve("shot.png").toString()

        harness.run(
            listOf("screenshot", "-o", output),
        ) { command -> harness.answered(harness.screenshotOf(pngBytes)).also { sent.add(command) } }

        assertEquals(listOf(Command.Screenshot(null, withTree = false)), sent)
    }

    @Test
    fun `prints the element's json`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("save.png")
        val save = sampleElement("Save")
        val commands = SLICE_ONE_COMMANDS + COMMAND_FIND
        val info = CommandResult.InfoResult("0.11.0", 1, commands, features = listOf(FEATURE_SCREENSHOT_TREE))

        val result =
            harness.run(listOf("screenshot", "--tag", "save", "-o", output.toString(), "--json")) { command ->
                when (command) {
                    Command.Info -> harness.answered(info)
                    is Command.Find -> harness.answered(CommandResult.Matches(listOf(save)))
                    else -> harness.answered(markedScreenshotOf(sampleWindow(listOf(save))))
                }
            }

        val json = (parseJson(result.stdout.trim()) as JsonParseResult.Parsed).value as JsonObject
        assertEquals(JsonNumber(0.0), json.fields["window"], result.output)
        assertEquals(JsonString("Save"), (json.fields["element"] as JsonObject).fields["name"])
        assertEquals(listOf(JsonNumber(80.0), JsonNumber(40.0)), listOf(json.fields["width"], json.fields["height"]))
        assertTrue(Files.exists(output))
    }
}
