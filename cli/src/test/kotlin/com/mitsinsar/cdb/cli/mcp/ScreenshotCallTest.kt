package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.marks.MarkText
import com.mitsinsar.cdb.cli.screenshot.markedScreenshotOf
import com.mitsinsar.cdb.cli.screenshot.sampleElement
import com.mitsinsar.cdb.cli.screenshot.sampleWindow
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.ScreenshotRequest
import com.mitsinsar.cdb.mcp.tools.cdb.TapRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.request.COMMAND_FIND
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOWS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private val MARK_FEATURES = listOf(FEATURE_SCREENSHOT_TREE, FEATURE_SELECTOR_MARK)
private val SAVE_BOUNDS = Bounds(10.0, 10.0, 40.0, 20.0)

class ScreenshotCallTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()
    private val screenshot = markedScreenshotOf(sampleWindow(listOf(sampleElement("Save", SAVE_BOUNDS))))

    @Test
    fun `answers the numbered picture and the list`() {
        val answer = tools().screenshot(ScreenshotRequest(marks = true)) as ToolAnswer.Succeeded

        val expectedText =
            "Captured 200x100 pixels at scale 2. Numbered 1 element; " +
                "pass a number as mark to tap, type and the other input tools.\n" +
                "1  push button \"Save\" 10,10 40x20 enabled showing"
        assertEquals(expectedText, answer.text)
        assertEquals(listOf(Command.Screenshot(null, withTree = true)), sent)
        assertNotEquals(listOf(screenshot.pngBase64), answer.images)
        val json = answer.json as JsonObject
        assertEquals(JsonNumber(0.0), json.fields["window"])
        val mark = (json.fields["marks"] as JsonArray).items.single() as JsonObject
        assertEquals(JsonString("Save"), mark.fields["name"])
    }

    @Test
    fun `keeps the numbers for the session`() {
        val tools = tools()
        tools.screenshot(ScreenshotRequest(marks = true))

        tools.tap(TapRequest(mark = 1))

        val element = MarkedElement("push button", "Save", null, 0, SAVE_BOUNDS)
        assertEquals(
            Command.Tap(TapTarget.ByMark(1, element), window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS),
            sent.last(),
        )
    }

    @Test
    fun `adds the notes to the text`() {
        val partial = markedScreenshotOf(sampleWindow(emptyList())).copy(isTreeComplete = false)

        val answer = tools(partial).screenshot(ScreenshotRequest(marks = true)) as ToolAnswer.Succeeded

        val notes =
            "No element in window 0 of Notes can be numbered; the picture has no boxes.\n" +
                MarkText.PARTIAL_TREE
        assertTrue(answer.text.endsWith(notes), answer.text)
    }

    @Test
    fun `adds the screen capture warning to the text`() {
        val captured = screenshot.copy(method = CaptureMethod.SCREEN_CAPTURE)

        val answer = tools(captured).screenshot(ScreenshotRequest(marks = true)) as ToolAnswer.Succeeded

        assertTrue(answer.text.endsWith(ScreenshotText.SCREEN_CAPTURED), answer.text)
    }

    @Test
    fun `fails when the answer has no tree`() {
        val answer = tools(screenshot.copy(tree = null)).screenshot(ScreenshotRequest(marks = true))

        val expected =
            "Notes (pid 101) sent a screenshot without its window's tree. " +
                "Check that cdb and the agent are the same version."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `names the marks parameter when the agent is too old`() {
        val answer = tools(features = emptyList()).screenshot(ScreenshotRequest(marks = true))

        val message = (answer as ToolAnswer.Failed).message
        assertTrue(message.contains("\"marks\""), message)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `answers an element's crop as the image`() {
        val answer = tools().screenshot(ScreenshotRequest(text = "Save")) as ToolAnswer.Succeeded

        assertEquals("Captured push button \"Save\": 80x40 pixels at scale 2.", answer.text)
        assertEquals(1, answer.images.size)
        val json = answer.json as JsonObject
        assertEquals(listOf(JsonNumber(80.0), JsonNumber(0.0)), listOf(json.fields["width"], json.fields["window"]))
        assertFalse(json.fields.containsKey("path"), "JSON: $json")
    }

    @Test
    fun `answers one image per window`() {
        val dialog = WindowInfo(1, "Dialog", WindowKind.DIALOG, Bounds(0.0, 0.0, 100.0, 50.0), 2.0, emptyList(), 0)
        val main = dialog.copy(index = 0, title = "Main", kind = WindowKind.FRAME, ownerIndex = null)

        val answer = tools(windows = listOf(main, dialog)).screenshot(ScreenshotRequest(allWindows = true))

        val succeeded = answer as ToolAnswer.Succeeded
        val expectedText =
            "Window 0 \"Main\": 200x100 pixels at scale 2.\nWindow 1 \"Dialog\": 200x100 pixels at scale 2."
        assertEquals(expectedText, succeeded.text)
        assertEquals(2, succeeded.images.size)
        assertEquals(2, ((succeeded.json as JsonObject).fields["windows"] as JsonArray).items.size)
    }

    @Test
    fun `saves the picture to output`() {
        val output = home.resolve("shot.png")

        val answer = tools().screenshot(ScreenshotRequest(output = output.toString())) as ToolAnswer.Succeeded

        assertTrue(Files.isRegularFile(output), "No file at $output")
        assertEquals(JsonString(output.toString()), (answer.json as JsonObject).fields["path"])
        assertTrue(answer.text.endsWith("Saved to $output."), answer.text)
    }

    @Test
    fun `saves the element's crop to output`() {
        val output = home.resolve("save.png")

        val answer = tools().screenshot(ScreenshotRequest(text = "Save", output = output.toString()))

        val json = (answer as ToolAnswer.Succeeded).json as JsonObject
        assertEquals(
            listOf(JsonString(output.toString()), JsonNumber(80.0)),
            listOf(json.fields["path"], json.fields["width"]),
        )
        assertTrue(Files.isRegularFile(output), "No file at $output")
    }

    @Test
    fun `saves each window to its own file`() {
        val dialog = WindowInfo(1, "Dialog", WindowKind.DIALOG, Bounds(0.0, 0.0, 100.0, 50.0), 2.0, emptyList(), 0)
        val main = dialog.copy(index = 0, title = "Main", kind = WindowKind.FRAME, ownerIndex = null)
        val request = ScreenshotRequest(allWindows = true, output = home.resolve("shot.png").toString())

        tools(windows = listOf(main, dialog)).screenshot(request)

        assertTrue(Files.isRegularFile(home.resolve("shot-1.png")), "No file for window 1")
    }

    @Test
    fun `refuses marks with an element`() {
        val answer = tools().screenshot(ScreenshotRequest(text = "Save", marks = true))

        val expected =
            "A screenshot of one element takes no \"marks\"; \"marks\" numbers the elements of a whole window."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `refuses all windows with a window`() {
        val answer = tools().screenshot(ScreenshotRequest(window = "1", allWindows = true))

        val expected = "\"allWindows\" captures every window, so it takes no \"window\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
        assertEquals(emptyList<Command>(), sent)
    }

    private fun tools(
        answer: CommandResult.ScreenshotResult = screenshot,
        features: List<String> = MARK_FEATURES,
        windows: List<WindowInfo> = emptyList(),
    ): CliCdbTools {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val commands = SLICE_ONE_COMMANDS + COMMAND_FIND + COMMAND_WINDOWS
        val info = CommandResult.InfoResult("0.7.0", windowCount = 1, commands, features = features)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering answered(info)
            sent.add(command)
            when (command) {
                is Command.Screenshot -> answered(answer)
                is Command.Find -> answered(CommandResult.Matches(listOf(sampleElement("Save", SAVE_BOUNDS))))
                Command.ListWindows -> answered(CommandResult.WindowList(windows))
                else -> answered(CommandResult.Tapped(null))
            }
        }
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
