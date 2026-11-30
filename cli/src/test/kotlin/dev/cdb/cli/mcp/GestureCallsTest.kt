package dev.cdb.cli.mcp

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.gesture.GESTURE_INFO
import dev.cdb.cli.gesture.answered
import dev.cdb.cli.gesture.failed
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.text.summarize
import dev.cdb.cli.writePortFile
import dev.cdb.mcp.tools.ToolOutcome
import dev.cdb.mcp.tools.cdb.DragRequest
import dev.cdb.mcp.tools.cdb.LongPressRequest
import dev.cdb.mcp.tools.cdb.PointerGestureRequest
import dev.cdb.mcp.tools.cdb.ScrollRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.cdbToolRegistry
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.parseJson
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import dev.cdb.protocol.request.DRAG_DEFAULT_STEPS
import dev.cdb.protocol.request.LONG_PRESS_DEFAULT_MS
import dev.cdb.protocol.request.ScrollDirection
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val laterRow =
    UiNode("text", "Row 40", null, emptySet(), null, Bounds(0.0, 100.0, 200.0, 20.0), null, 0, emptyList())
private val settings =
    UiNode("button", "Settings", null, emptySet(), null, Bounds(0.0, 0.0, 80.0, 20.0), null, 0, emptyList())
private val severalMatches = AgentError.Ambiguous(listOf(settings, settings))

class GestureCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()

    @Test
    fun `double-taps the element the agent reports`() {
        val result = CommandResult.DoubleTapped(settings)

        val answer = toolsAnswering(result).doubleTap(PointerGestureRequest(text = "Settings"))

        val target = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)
        assertEquals(listOf<Command>(Command.DoubleTap(target, window = null)), sent)
        assertEquals(ToolAnswer.Succeeded("Double-tapped ${summarize(settings)}", encoded(result)), answer)
    }

    @Test
    fun `fails when the agent answers with another kind of result`() {
        val answer =
            toolsAnswering(
                CommandResult.Hovered(settings),
            ).rightClick(PointerGestureRequest(text = "Settings"))

        assertEquals(true, answer is ToolAnswer.Failed)
    }

    @Test
    fun `names the mcp parameters when a hover has no target`() {
        val answer = toolsAnswering(CommandResult.Hovered(settings)).hover(PointerGestureRequest())

        assertEquals(ToolAnswer.InvalidArguments("Give exactly one of \"text\", \"tag\" or \"at\"."), answer)
    }

    @Test
    fun `holds a long press for the default time when no hold is given`() {
        val result = CommandResult.LongPressed(settings)

        val answer = toolsAnswering(result).longPress(LongPressRequest(PointerGestureRequest(tag = "photo")))

        val target = TapTarget.ByTag("photo", index = null)
        assertEquals(listOf<Command>(Command.LongPress(target, window = null, LONG_PRESS_DEFAULT_MS)), sent)
        assertEquals(ToolAnswer.Succeeded("Long-pressed ${summarize(settings)}", encoded(result)), answer)
    }

    @Test
    fun `reads a scroll until call`() {
        val result = CommandResult.ScrolledTo(laterRow, steps = 12)

        val answer = toolsAnswering(result).scroll(ScrollRequest(until = "Row 40", inTag = "rows", timeoutMs = 4_000))

        val until = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)
        val rows = TapTarget.ByTag("rows", index = null)
        val expected = Command.ScrollUntil(until, rows, window = null, ScrollDirection.DOWN, 50, 4_000)
        assertEquals(listOf<Command>(expected), sent)
        assertEquals(ToolAnswer.Succeeded("Scrolled to text \"Row 40\" in 12 steps", encoded(result)), answer)
    }

    @Test
    fun `scrolls by the default steps when only a direction is given`() {
        val result = CommandResult.Scrolled(container = null, steps = 3)

        val answer = toolsAnswering(result).scroll(ScrollRequest(direction = ScrollDirection.UP))

        assertEquals(listOf<Command>(Command.Scroll(null, null, ScrollDirection.UP, steps = 3)), sent)
        assertEquals(ToolAnswer.Succeeded("Scrolled up 3 steps", encoded(result)), answer)
    }

    @Test
    fun `names steps and until when a scroll gives both`() {
        val answer = toolsAnswering(CommandResult.Scrolled(null, 3)).scroll(ScrollRequest(steps = 5, until = "Row 40"))

        val expected = "\"steps\" does not go with \"until\"; \"until\" scrolls until the element shows."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `names the container parameters when a scroll gives two`() {
        val answer = toolsAnswering(CommandResult.Scrolled(null, 3)).scroll(ScrollRequest(inText = "A", inTag = "b"))

        assertEquals(ToolAnswer.InvalidArguments("Give at most one of \"in\" and \"inTag\"."), answer)
    }

    @Test
    fun `drags with the default steps and duration`() {
        val result = CommandResult.Dragged(from = settings, to = laterRow)

        val answer = toolsAnswering(result).drag(DragRequest(PointerGestureRequest(text = "Settings"), toTag = "done"))

        val from = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)
        val expected =
            Command.Drag(
                from,
                TapTarget.ByTag("done", null),
                null,
                DRAG_DEFAULT_STEPS,
                DRAG_DEFAULT_DURATION_MS,
            )
        assertEquals(listOf<Command>(expected), sent)
        assertEquals(
            ToolAnswer.Succeeded("Dragged ${summarize(settings)} to ${summarize(laterRow)}", encoded(result)),
            answer,
        )
    }

    @Test
    fun `refuses a drag with two to parameters`() {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val registry = cdbToolRegistry(toolsAnswering(CommandResult.Dragged(settings, laterRow)))

        val outcome = registry.find("drag")?.call(arguments("""{"text":"A","to":"B","toTag":"b"}"""))

        assertEquals(ToolOutcome.InvalidArguments("Give at most one of \"to\" and \"toTag\"."), outcome)
    }

    @Test
    fun `names the drag end parameters when no end is given`() {
        val answer =
            toolsAnswering(
                CommandResult.Dragged(settings, laterRow),
            ).drag(DragRequest(PointerGestureRequest(text = "A")))

        val expected = "Give exactly one of \"to\", \"toTag\" or \"toAt\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `names the index parameter when several elements match a gesture`() {
        val answer = toolsAnswering(failed(severalMatches)).doubleTap(PointerGestureRequest(text = "Settings"))

        assertEquals("2 elements match in Notes (pid 101); use \"index\" to pick one:", firstLineOf(answer))
    }

    @Test
    fun `names the container index parameter when several containers match a scroll`() {
        val answer = toolsAnswering(failed(severalMatches)).scroll(ScrollRequest(inTag = "rows"))

        assertEquals("2 elements match in Notes (pid 101); use \"inIndex\" to pick one:", firstLineOf(answer))
    }

    @Test
    fun `names both index parameters when several elements match a drag end`() {
        val drag = DragRequest(PointerGestureRequest(text = "Settings"), toTag = "done")

        val answer = toolsAnswering(failed(severalMatches)).drag(drag)

        val expected = "2 elements match in Notes (pid 101); use \"index\" or \"toIndex\" to pick one:"
        assertEquals(expected, firstLineOf(answer))
    }

    private fun toolsAnswering(result: CommandResult): CliCdbTools = toolsAnswering(answered(result))

    private fun toolsAnswering(answer: ClientResult): CliCdbTools {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering answered(GESTURE_INFO)
            sent.add(command)
            answer
        }
    }

    private fun firstLineOf(answer: ToolAnswer): String = (answer as ToolAnswer.Failed).message.lines().first()

    private fun encoded(result: CommandResult) = CommandResultCodec.encodeObject(result)

    private fun arguments(json: String): JsonObject = (parseJson(json) as JsonParseResult.Parsed).value as JsonObject
}
