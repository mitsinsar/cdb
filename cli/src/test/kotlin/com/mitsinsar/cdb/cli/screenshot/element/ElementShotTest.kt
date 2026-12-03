package com.mitsinsar.cdb.cli.screenshot.element

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.Mark
import com.mitsinsar.cdb.cli.marks.MarkSet
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.ShotWindow
import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import com.mitsinsar.cdb.cli.screenshot.readPng
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_FIND
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.request.markedElementOf
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.SCROLL_PANE_ROLE
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.nio.file.Path
import java.util.Base64

private const val RED = 0xFFFF0000.toInt()
private const val WINDOW_INDEX = 1

class ElementShotTest {
    @TempDir
    lateinit var home: Path

    private val marks = MemoryMarkStore()
    private val app = samplePortFile(pid = 101, name = "Notes")
    private val sent = mutableListOf<Command>()
    private val save = buttonAt(Bounds(1.0, 1.0, 2.0, 2.0))
    private val byText = TargetDraft.Given(TapTarget.ByText("Save", TextMatch.EXACT, index = null))
    private var duringScreenshot: () -> Unit = {}
    private var features = listOf(FEATURE_SCREENSHOT_TREE, FEATURE_SELECTOR_MARK)

    @Test
    fun `crops the found element from its window`() {
        val outcome = shoot(byText, listOf(save), windowOf(save))

        val cropped = (outcome as ElementShotOutcome.Cropped).cropped
        assertEquals(PixelBox(1, 1, 2, 2), cropped.picture.crop)
        val image = readPng(cropped.picture.png) ?: error("The crop is not a PNG")
        assertEquals(listOf(2, 2, RED), listOf(image.width, image.height, image.getRGB(0, 0)))
    }

    @Test
    fun `captures the element's window by index`() {
        shoot(byText, listOf(save), windowOf(save))

        assertEquals(Command.Screenshot(WindowSelector.ByIndex(WINDOW_INDEX), withTree = true), sent.last())
    }

    @Test
    fun `exits one when several elements match`() {
        val outcome = shoot(byText, listOf(save, save), windowOf(save))

        val failure = (outcome as ElementShotOutcome.Failed).failure
        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertTrue(failure.message.startsWith("2 elements match in Notes (pid 101)"), failure.message)
    }

    @Test
    fun `exits one when the element moved`() {
        val outcome = shoot(byText, listOf(save), windowOf(buttonAt(Bounds(3.0, 3.0, 1.0, 1.0))))

        val failure = (outcome as ElementShotOutcome.Failed).failure
        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertEquals(ElementShotText.moved(markedElementOf(save)), failure.message)
    }

    @Test
    fun `exits one when the element is not visible`() {
        val hidden = buttonAt(Bounds(1.0, 3.0, 2.0, 2.0))
        val pane = buttonAt(Bounds(0.0, 0.0, 4.0, 2.0)).copy(role = SCROLL_PANE_ROLE, children = listOf(hidden))

        val outcome = shoot(byText, listOf(hidden), windowOf(pane))

        val failure = (outcome as ElementShotOutcome.Failed).failure
        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
        assertTrue(failure.message.contains("is not visible in window 1 \"Notes\""), failure.message)
    }

    @Test
    fun `crops a numbered element without finding it`() {
        writePortFile(home, app)
        marks.save(app, MarkSet(WINDOW_INDEX, listOf(Mark(1, markedElementOf(save)))))

        val outcome = shoot(TargetDraft.Numbered(1), emptyList(), windowOf(save))

        assertEquals(PixelBox(1, 1, 2, 2), (outcome as ElementShotOutcome.Cropped).cropped.picture.crop)
        assertFalse(sent.any { command -> command is Command.Find }, "Sent: $sent")
    }

    @Test
    fun `crops the element numbered before the capture when the numbers change during it`() {
        writePortFile(home, app)
        marks.save(app, MarkSet(WINDOW_INDEX, listOf(Mark(1, markedElementOf(save)))))
        val elsewhere = buttonAt(Bounds(3.0, 3.0, 1.0, 1.0))
        duringScreenshot = { marks.save(app, MarkSet(WINDOW_INDEX, listOf(Mark(1, markedElementOf(elsewhere))))) }

        val outcome = shoot(TargetDraft.Numbered(1), emptyList(), windowOf(save))

        assertEquals(PixelBox(1, 1, 2, 2), (outcome as ElementShotOutcome.Cropped).cropped.picture.crop)
    }

    @Test
    fun `names a screenshot of one element when the agent is too old for it`() {
        features = emptyList()

        val outcome = shoot(byText, listOf(save), windowOf(save))

        val failure = (outcome as ElementShotOutcome.Failed).failure
        val refusal =
            "The agent in Notes (pid 101) is older and doesn't support a screenshot of one element; " +
                "relaunch it with cdb launch"
        assertEquals(ExitCode.NO_APP, failure.exitCode)
        assertEquals(refusal, failure.message)
    }

    private fun shoot(
        target: TargetDraft,
        matches: List<UiNode>,
        window: WindowTree,
    ): ElementShotOutcome {
        writePortFile(home, app)
        val request = ElementShotRequest(ShotWindow(app = null, window = null), target, CLI_FLAG_NAMES)
        return takeElementShot(request, runnerAnswering(matches, window), marks)
    }

    private fun runnerAnswering(
        matches: List<UiNode>,
        window: WindowTree,
    ): CommandRunner {
        val info =
            CommandResult.InfoResult(
                "0.11.0",
                windowCount = 2,
                commands = SLICE_ONE_COMMANDS + COMMAND_FIND,
                features = features,
            )
        return CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, marks)) { _, command, _ ->
            if (command != Command.Info) sent.add(command)
            when (command) {
                Command.Info -> answered(info)
                is Command.Find -> answered(CommandResult.Matches(matches))
                else -> answeredScreenshot(window)
            }
        }
    }

    private fun answeredScreenshot(window: WindowTree): ClientResult {
        duringScreenshot()
        return answered(screenshotOf(window))
    }

    private fun buttonAt(bounds: Bounds): UiNode =
        UiNode("push button", "Save", null, setOf(NodeState.SHOWING), null, bounds, null, WINDOW_INDEX, emptyList())

    private fun windowOf(child: UiNode): WindowTree {
        val frameBounds = Bounds(0.0, 0.0, 4.0, 4.0)
        val frame = UiNode("frame", "Notes", null, setOf(NodeState.SHOWING), null, frameBounds, null, 1, listOf(child))
        return WindowTree(WINDOW_INDEX, "Notes", frame)
    }

    private fun screenshotOf(window: WindowTree): CommandResult.ScreenshotResult {
        val image = BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(1, 1, RED)
        val png = Base64.getEncoder().encodeToString(pngBytesOf(image))
        return CommandResult.ScreenshotResult(png, 4, 4, 1.0, CaptureMethod.SKIKO_SNAPSHOT, window)
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
