package dev.cdb.cli.mcp

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.screenshot.markedScreenshotOf
import dev.cdb.cli.screenshot.sampleElement
import dev.cdb.cli.screenshot.sampleWindow
import dev.cdb.cli.writePortFile
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.TapRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import dev.cdb.protocol.request.FEATURE_SELECTOR_MARK
import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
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
        assertNotEquals(screenshot.pngBase64, answer.image)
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
        assertEquals(Command.Tap(TapTarget.ByMark(1, element), window = null), sent.last())
    }

    private fun tools(): CliCdbTools {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val info = CommandResult.InfoResult("0.7.0", windowCount = 1, SLICE_ONE_COMMANDS, features = MARK_FEATURES)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering answered(info)
            sent.add(command)
            if (command is Command.Screenshot) answered(screenshot) else answered(CommandResult.Tapped(null))
        }
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
