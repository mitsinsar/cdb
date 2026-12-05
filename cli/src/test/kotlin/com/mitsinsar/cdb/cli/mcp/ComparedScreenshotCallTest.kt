package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.screenshot.markedScreenshotOf
import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import com.mitsinsar.cdb.cli.screenshot.sampleWindow
import com.mitsinsar.cdb.cli.selection.START_AN_APP
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.CompareArguments
import com.mitsinsar.cdb.mcp.tools.cdb.ScreenshotRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64

private const val RED = 0xFFFF0000.toInt()

class ComparedScreenshotCallTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val screenshot = markedScreenshotOf(sampleWindow(emptyList()))
    private val baseline by lazy { folder.resolve("baseline.png") }
    private val output by lazy { folder.resolve("now.png") }

    @Test
    fun `answers matched when the picture equals the baseline`() {
        Files.write(baseline, Base64.getDecoder().decode(screenshot.pngBase64))

        val answer = tools().screenshot(comparedRequest()) as ToolAnswer.Succeeded

        assertEquals(JsonBoolean(true), compareFieldsOf(answer)["matches"])
        assertEquals(listOf(screenshot.pngBase64), answer.images)
    }

    @Test
    fun `answers succeeded with the difference image when they differ`() {
        val other = BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB)
        other.setRGB(0, 0, RED)
        Files.write(baseline, pngBytesOf(other))

        val answer = tools().screenshot(comparedRequest()) as ToolAnswer.Succeeded

        assertEquals(JsonBoolean(false), compareFieldsOf(answer)["matches"])
        val diff = Base64.getEncoder().encodeToString(Files.readAllBytes(folder.resolve("now-diff.png")))
        assertEquals(listOf(screenshot.pngBase64, diff), answer.images)
    }

    @Test
    fun `includes the diagnosis when no app is running`() {
        Files.write(baseline, Base64.getDecoder().decode(screenshot.pngBase64))
        val tools = cliToolsDiagnosing(home, listOf(START_AN_APP)) { _ -> error("No app should be asked") }

        val answer = tools.screenshot(comparedRequest())

        assertEquals(ToolAnswer.Failed(DiscoveryText.noAppRunning(home) + "\n" + START_AN_APP.message), answer)
    }

    @Test
    fun `refuses compare without output`() {
        val request = ScreenshotRequest(compare = CompareArguments(compare = baseline.toString()))

        val answer = tools().screenshot(request)

        val expected = "compare needs output: the file to save this screenshot to, as cdb screenshot -o does."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `refuses compare with marks`() {
        val answer = tools().screenshot(comparedRequest().copy(marks = true))

        val expected =
            "\"marks\" draws boxes on the screenshot, so it cannot be compared with a baseline. Leave out one of them."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `answers failed when the baseline is missing`() {
        val answer = tools().screenshot(comparedRequest())

        val expected =
            "The baseline $baseline does not exist. Save one first with a screenshot whose \"output\" is $baseline."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `names the mcp parameters when the output is the baseline`() {
        val request = comparedRequest().copy(output = baseline.toString())

        val answer = tools().screenshot(request)

        val expected =
            "The screenshot would be written over the baseline $baseline, so it would always match. " +
                "Write it to another file with \"output\", such as \"output\": \"current.png\"."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `names the mcp parameters when the difference image is the output`() {
        val request = comparedRequest()
        val sameAsOutput = request.copy(compare = request.compare.copy(diff = output.toString()))

        val answer = tools().screenshot(sameAsOutput)

        val expected =
            "The difference image would be written over the screenshot $output, so the screenshot would be lost. " +
                "Give another file with \"diff\" or \"output\", such as \"diff\": \"diff.png\"."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `refuses a malformed mask`() {
        val request = comparedRequest()
        val masked = request.copy(compare = request.compare.copy(masks = listOf("1,2")))

        val answer = tools().screenshot(masked)

        val expected = "\"masks\" needs x,y,width,height in window coordinates, such as 10,20,200,30, not \"1,2\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `refuses a tolerance above a hundred percent`() {
        val request = comparedRequest()
        val tolerant = request.copy(compare = request.compare.copy(tolerance = 101.0))

        val answer = tools().screenshot(tolerant)

        val message = (answer as ToolAnswer.InvalidArguments).message
        assertTrue(message.startsWith("\"tolerance\""), message)
    }

    private fun comparedRequest(): ScreenshotRequest =
        ScreenshotRequest(output = output.toString(), compare = CompareArguments(compare = baseline.toString()))

    private fun compareFieldsOf(answer: ToolAnswer.Succeeded): Map<String, Any> =
        ((answer.json as JsonObject).fields["compare"] as JsonObject).fields

    private fun tools(): CliCdbTools {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val features = listOf(FEATURE_SCREENSHOT_TREE)
        val info = CommandResult.InfoResult("0.11.0", windowCount = 1, SLICE_ONE_COMMANDS, features = features)
        return cliToolsAnswering(home) { command ->
            when (command) {
                Command.Info -> answered(info)
                else -> answered(screenshot)
            }
        }
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
