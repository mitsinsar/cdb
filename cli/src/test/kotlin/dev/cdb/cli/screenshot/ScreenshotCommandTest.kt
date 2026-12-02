package dev.cdb.cli.screenshot

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.marks.StoredMarks
import dev.cdb.cli.marks.sampleMarkSet
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.parseJson
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.COMMAND_FIND
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.Base64

private val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

class ScreenshotCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val marks = MemoryMarkStore()

    @Test
    fun `writes the decoded png and prints its absolute path`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png")

        val result = run(listOf("screenshot", "-o", output.toString())) { answered(screenshotOf(pngBytes)) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals(output.toAbsolutePath().normalize().toString() + "\n", result.stdout)
        assertArrayEquals(pngBytes, Files.readAllBytes(output))
        assertEquals("", result.stderr)
    }

    @Test
    fun `overwrites an existing file`() {
        writePortFile(home, notes)
        val output = Files.write(outputFolder.resolve("shot.png"), byteArrayOf(1, 2, 3))

        run(listOf("screenshot", "-o", output.toString())) { answered(screenshotOf(pngBytes)) }

        assertArrayEquals(pngBytes, Files.readAllBytes(output))
    }

    @Test
    fun `sends the window to capture`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val output = outputFolder.resolve("shot.png").toString()

        run(listOf("screenshot", "-o", output, "-w", "Main")) { command ->
            answered(screenshotOf(pngBytes)).also { sent.add(command) }
        }

        assertEquals(listOf(Command.Screenshot(WindowSelector.ByTitle("Main"))), sent)
    }

    @Test
    fun `prints json without the image when json is asked`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png")
        val screenshot = screenshotOf(pngBytes)

        val result = run(listOf("screenshot", "--json", "-o", output.toString())) { answered(screenshot) }

        val absolute = output.toAbsolutePath().normalize()
        assertEquals(savedScreenshotJson(absolute, screenshot).toJsonText() + "\n", result.stdout)
    }

    @Test
    fun `warns on stderr when the screen was captured`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png").toString()
        val screenshot = screenshotOf(pngBytes, CaptureMethod.SCREEN_CAPTURE)

        val result = run(listOf("screenshot", "-o", output)) { answered(screenshot) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertTrue(result.stderr.contains("Screen Recording"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `prints no screen capture warning when the capture method is unknown`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png").toString()
        val screenshot = screenshotOf(pngBytes, CaptureMethod.UNKNOWN)

        val result = run(listOf("screenshot", "-o", output)) { answered(screenshot) }

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("", result.stderr)
    }

    @Test
    fun `exits two without asking the app when the output folder does not exist`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val output = outputFolder.resolve("missing").resolve("shot.png").toString()

        val result =
            run(listOf("screenshot", "-o", output)) { command ->
                answered(screenshotOf(pngBytes)).also { sent.add(command) }
            }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("does not exist"), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `exits two without asking the app when the output is a folder`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        val result =
            run(listOf("screenshot", "-o", outputFolder.toString())) { command ->
                answered(screenshotOf(pngBytes)).also { sent.add(command) }
            }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("$outputFolder is a folder"), "Stderr: ${result.stderr}")
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `exits two naming the path and the cause when the file cannot be written`() {
        writePortFile(home, notes)
        val readOnlyFolder = Files.createDirectory(outputFolder.resolve("read-only"))
        Files.setPosixFilePermissions(readOnlyFolder, PosixFilePermissions.fromString("r-xr-xr-x"))
        val output = readOnlyFolder.resolve("shot.png")

        val result = run(listOf("screenshot", "-o", output.toString())) { answered(screenshotOf(pngBytes)) }

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        val expected = "Could not write the screenshot to ${output.toAbsolutePath().normalize()}: AccessDeniedException"
        assertTrue(result.stderr.startsWith(expected), "Stderr: ${result.stderr}")
    }

    @Test
    fun `names the absolute path when a relative output cannot be written`() {
        writePortFile(home, notes)
        val readOnlyFolder = Files.createDirectory(outputFolder.resolve("read-only"))
        Files.setPosixFilePermissions(readOnlyFolder, PosixFilePermissions.fromString("r-xr-xr-x"))
        val output = readOnlyFolder.resolve("shot.png")
        val relativeOutput = Path.of("").toAbsolutePath().relativize(output)

        val result = run(listOf("screenshot", "-o", relativeOutput.toString())) { answered(screenshotOf(pngBytes)) }

        val expected = "Could not write the screenshot to ${output.toAbsolutePath().normalize()}: "
        assertTrue(result.stderr.startsWith(expected), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits four when the image is not valid base64`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png")
        val broken = screenshotOf(pngBytes).copy(pngBase64 = "not base64!")

        val result = run(listOf("screenshot", "-o", output.toString())) { answered(broken) }

        assertEquals(ExitCode.AGENT_ERROR.value, result.statusCode)
        assertEquals(false, Files.exists(output))
    }

    @Test
    fun `describes the default window as the first showing one`() {
        val result = run(listOf("screenshot", "--help")) { answered(screenshotOf(pngBytes)) }

        assertTrue(result.stdout.contains("first showing window"), "Help: ${result.stdout}")
        assertFalse(result.stdout.contains("All windows"), "Help: ${result.stdout}")
    }

    @Test
    fun `asks for the tree with marks`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png").toString()

        val run = runWithTree(listOf("screenshot", "--marks", "-o", output))

        assertEquals(listOf(Command.Screenshot(null, withTree = true)), run.sent)
    }

    @Test
    fun `prints the path and the numbered list`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png")

        val run = runWithTree(listOf("screenshot", "--marks", "-o", output.toString()))

        val expectedLine = "1  push button \"Save\" 10,10 40x20 enabled showing"
        assertEquals("${output.toAbsolutePath().normalize()}\n$expectedLine\n", run.result.stdout)
        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertTrue(readPng(Files.readAllBytes(output)) != null)
    }

    @Test
    fun `writes marks and window in json`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png").toString()

        val run = runWithTree(listOf("screenshot", "--marks", "--json", "-o", output))

        val json = (parseJson(run.result.stdout.trim()) as JsonParseResult.Parsed).value as JsonObject
        assertEquals(JsonNumber(0.0), json.fields["window"])
        val mark = (json.fields["marks"] as JsonArray).items.single() as JsonObject
        assertEquals(JsonNumber(1.0), mark.fields["number"])
        assertEquals(JsonString("Save"), mark.fields["name"])
        assertEquals(JsonNumber(200.0), json.fields["width"])
    }

    @Test
    fun `asks for no tree without marks`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()
        val output = outputFolder.resolve("shot.png").toString()

        run(
            listOf("screenshot", "-o", output),
        ) { command -> answered(screenshotOf(pngBytes)).also { sent.add(command) } }

        assertEquals(listOf(Command.Screenshot(null, withTree = false)), sent)
    }

    @Test
    fun `refuses an agent without the tree feature`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("shot.png").toString()

        val run = runWithTree(listOf("screenshot", "--marks", "-o", output), features = emptyList())

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--marks or --mask-tag"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `keeps the previous numbers when the picture cannot be written`() {
        writePortFile(home, notes)
        marks.save(notes, sampleMarkSet())
        val readOnlyFolder = Files.createDirectory(outputFolder.resolve("read-only"))
        Files.setPosixFilePermissions(readOnlyFolder, PosixFilePermissions.fromString("r-xr-xr-x"))

        val run = runWithTree(listOf("screenshot", "--marks", "-o", readOnlyFolder.resolve("shot.png").toString()))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(StoredMarks.Found(sampleMarkSet()), marks.load(notes))
    }

    @Test
    fun `exits one when the screenshot differs`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage())
        val output = outputFolder.resolve("shot.png")

        val run = runWithTree(listOf("screenshot", "--compare", baseline.toString(), "-o", output.toString()))

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("", run.result.stdout)
        assertTrue(run.result.stderr.contains("differs from $baseline"), "Stderr: ${run.result.stderr}")
        assertTrue(Files.exists(outputFolder.resolve("shot-diff.png")))
    }

    @Test
    fun `prints json and exits one when it differs`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage())
        val output = outputFolder.resolve("shot.png").toString()

        val run = runWithTree(listOf("screenshot", "--json", "--compare", baseline.toString(), "-o", output))

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        val json = (parseJson(run.result.stdout.trim()) as JsonParseResult.Parsed).value as JsonObject
        val compare = json.fields["compare"] as JsonObject
        assertEquals(JsonBoolean(false), compare.fields["matches"])
        assertEquals(JsonNumber(20_000.0), compare.fields["differentPixels"])
    }

    @Test
    fun `refuses marks with compare`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage())

        val run = runWithTree(listOf("screenshot", "--marks", "--compare", baseline.toString()))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("cannot be compared with a baseline"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses tolerance without compare`() {
        writePortFile(home, notes)

        val run = runWithTree(listOf("screenshot", "--tolerance", "1%"))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--tolerance needs --compare."), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses a missing baseline before capturing`() {
        writePortFile(home, notes)
        val baseline = outputFolder.resolve("baseline.png")

        val run = runWithTree(listOf("screenshot", "--compare", baseline.toString()))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected = "The baseline $baseline does not exist. Save one first with cdb screenshot -o $baseline.\n"
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses an output that is the baseline`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage())
        val sameFile = outputFolder.resolve(".").resolve("baseline.png").toString()

        val run = runWithTree(listOf("screenshot", "--compare", baseline.toString(), "-o", sameFile))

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
        writePortFile(home, notes)

        val run = runWithTree(listOf("screenshot", "--compare", ScreenshotText.DEFAULT_OUTPUT_FILE))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("would be written over the baseline"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses a difference image that is the baseline`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()

        val run = runWithTree(listOf("screenshot", "--compare", baseline, "--diff", baseline, "-o", output))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "The difference image would be written over the baseline $baseline. " +
                "Give another file with --diff, such as --diff diff.png.\n"
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `refuses a difference image that is the output`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()

        val run = runWithTree(listOf("screenshot", "--compare", baseline, "--diff", output, "-o", output))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "The difference image would be written over the screenshot $output, so the screenshot would be lost. " +
                "Give another file with --diff or -o, such as --diff diff.png.\n"
        assertEquals(expected, run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `asks for the tree only for mask tags`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()
        val taggedTree = sampleWindow(listOf(sampleElement("Save").copy(testTag = "save")))

        val tagged =
            runWithTree(
                listOf("screenshot", "--compare", baseline, "--mask-tag", "save", "-o", output),
                screenshot = markedScreenshotOf(taggedTree),
            )
        val untagged = runWithTree(listOf("screenshot", "--compare", baseline, "-o", output))

        assertEquals(listOf(Command.Screenshot(null, withTree = true)), tagged.sent)
        assertEquals(listOf(Command.Screenshot(null, withTree = false)), untagged.sent)
    }

    @Test
    fun `refuses a mask tag no element has`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()

        val run = runWithTree(listOf("screenshot", "--compare", baseline, "--mask-tag", "clock", "-o", output))

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        val expected =
            "No element in window 0 of Notes has the test tag \"clock\", so it cannot be masked. " +
                "Run cdb dump --compact to see the tags.\n"
        assertEquals(expected, run.result.stderr)
    }

    @Test
    fun `says the tree was cut short when a mask tag is not in the part read`() {
        writePortFile(home, notes)
        val baseline = writeBaseline(redImage()).toString()
        val output = outputFolder.resolve("shot.png").toString()
        val partial = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))).copy(isTreeComplete = false)

        val run =
            runWithTree(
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

    @Test
    fun `prints the element's json`() {
        writePortFile(home, notes)
        val output = outputFolder.resolve("save.png")
        val save = sampleElement("Save")
        val commands = SLICE_ONE_COMMANDS + COMMAND_FIND
        val info = CommandResult.InfoResult("0.11.0", 1, commands, features = listOf(FEATURE_SCREENSHOT_TREE))

        val result =
            run(listOf("screenshot", "--tag", "save", "-o", output.toString(), "--json")) { command ->
                when (command) {
                    Command.Info -> answered(info)
                    is Command.Find -> answered(CommandResult.Matches(listOf(save)))
                    else -> answered(markedScreenshotOf(sampleWindow(listOf(save))))
                }
            }

        val json = (parseJson(result.stdout.trim()) as JsonParseResult.Parsed).value as JsonObject
        assertEquals(JsonNumber(0.0), json.fields["window"], result.output)
        assertEquals(JsonString("Save"), (json.fields["element"] as JsonObject).fields["name"])
        assertEquals(listOf(JsonNumber(80.0), JsonNumber(40.0)), listOf(json.fields["width"], json.fields["height"]))
        assertTrue(Files.exists(output))
    }

    private fun redImage(): BufferedImage {
        val image = BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(0, 0, 200, 100, IntArray(200 * 100) { 0xFFFF0000.toInt() }, 0, 200)
        return image
    }

    private fun writeBaseline(image: BufferedImage): Path =
        Files.write(outputFolder.resolve("baseline.png"), pngBytesOf(image)).toAbsolutePath().normalize()

    private fun screenshotOf(
        png: ByteArray,
        method: CaptureMethod = CaptureMethod.SKIKO_SNAPSHOT,
    ) = CommandResult.ScreenshotResult(Base64.getEncoder().encodeToString(png), 800, 600, 2.0, method)

    private data class MarkedRun(
        val result: CliktCommandTestResult,
        val sent: List<Command>,
    )

    private fun runWithTree(
        arguments: List<String>,
        features: List<String> = listOf(FEATURE_SCREENSHOT_TREE),
        screenshot: CommandResult.ScreenshotResult = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save")))),
    ): MarkedRun {
        val sent = mutableListOf<Command>()
        val info = CommandResult.InfoResult("0.7.0", windowCount = 1, features = features)
        val result =
            run(arguments) { command ->
                if (command == Command.Info) {
                    answered(info)
                } else {
                    answered(screenshot).also { sent.add(command) }
                }
            }
        return MarkedRun(result, sent)
    }

    private fun run(
        arguments: List<String>,
        send: (Command) -> ClientResult,
    ): CliktCommandTestResult {
        val runner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, command, _ -> send(command) }
        val command = CdbCommand().subcommands(ScreenshotCommand(runner, marks))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
