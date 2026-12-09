package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.assumePosixFileSystem
import com.mitsinsar.cdb.cli.marks.StoredMarks
import com.mitsinsar.cdb.cli.marks.sampleMarkSet
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.request.Command
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

class MarkedScreenshotCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val harness by lazy { ScreenshotCommandHarness(home) }

    @Test
    fun `asks for the tree with marks`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--marks", "-o", output))

        assertEquals(listOf(Command.Screenshot(null, withTree = true)), run.sent)
    }

    @Test
    fun `prints the path and the numbered list`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png")

        val run = harness.runWithTree(listOf("screenshot", "--marks", "-o", output.toString()))

        val expectedLine = "1  push button \"Save\" 10,10 40x20 enabled showing"
        assertEquals("${output.toAbsolutePath().normalize()}\n$expectedLine\n", run.result.stdout)
        assertEquals(ExitCode.DONE.value, run.result.statusCode)
        assertTrue(readPng(Files.readAllBytes(output)) != null)
    }

    @Test
    fun `writes marks and window in json`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--marks", "--json", "-o", output))

        val json = (parseJson(run.result.stdout.trim()) as JsonParseResult.Parsed).value as JsonObject
        assertEquals(JsonNumber(0.0), json.fields["window"])
        val mark = (json.fields["marks"] as JsonArray).items.single() as JsonObject
        assertEquals(JsonNumber(1.0), mark.fields["number"])
        assertEquals(JsonString("Save"), mark.fields["name"])
        assertEquals(JsonNumber(200.0), json.fields["width"])
    }

    @Test
    fun `refuses an agent without the tree feature`() {
        writePortFile(home, NOTES)
        val output = outputFolder.resolve("shot.png").toString()

        val run = harness.runWithTree(listOf("screenshot", "--marks", "-o", output), features = emptyList())

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertTrue(run.result.stderr.contains("--marks or --mask-tag"), "Stderr: ${run.result.stderr}")
        assertEquals(emptyList<Command>(), run.sent)
    }

    @Test
    fun `keeps the previous numbers when the picture cannot be written`() {
        assumePosixFileSystem()
        writePortFile(home, NOTES)
        harness.marks.save(NOTES, sampleMarkSet())
        val readOnlyFolder = Files.createDirectory(outputFolder.resolve("read-only"))
        Files.setPosixFilePermissions(readOnlyFolder, PosixFilePermissions.fromString("r-xr-xr-x"))

        val run =
            harness.runWithTree(
                listOf("screenshot", "--marks", "-o", readOnlyFolder.resolve("shot.png").toString()),
            )

        assertEquals(ExitCode.BAD_USAGE.value, run.result.statusCode)
        assertEquals(StoredMarks.Found(sampleMarkSet()), harness.marks.load(NOTES))
    }
}
