package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.tree.WindowSelection
import com.mitsinsar.cdb.agent.tree.closestWindowTitles
import com.mitsinsar.cdb.agent.tree.indexShowingWindows
import com.mitsinsar.cdb.agent.tree.selectWindows
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.awt.Window
import java.util.Base64

internal const val BLANK_SCREENSHOT_MESSAGE = "screenshot blank; on macOS grant Screen Recording to the app's process"

// AWT's own components draw only through their native peers, never into an image.
internal const val PLAIN_WINDOW_BLANK_MESSAGE =
    "The window is a plain AWT window, which cannot draw itself into an image, and capturing the screen where it " +
        "sits came back blank. Capture it while it is on screen and uncovered; on macOS, grant Screen Recording to " +
        "the app's process"

internal const val SCREEN_CAPTURE_TIMEOUT_MESSAGE =
    "Screen capture did not answer within $SCREEN_CAPTURE_TIMEOUT_MS ms. On Linux Wayland, AWT Robot screen " +
        "capture can block in the desktop portal; on macOS, grant Screen Recording to the app's process"

internal class ScreenshotCommand(
    private val treeCapture: TreeCapture,
    private val captureSteps: List<CaptureStep>,
    private val screenGrabber: ScreenGrabber,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val screenshot = command as Command.Screenshot
        return treeCapture
            .runAfterAnnouncement { run ->
                captureSelectedWindow(screenshot, run)
            }.toOutcome(treeCapture.timeoutMessage) { shot ->
                answer(shot, screenshot.window)
            }
    }

    private fun captureSelectedWindow(
        screenshot: Command.Screenshot,
        run: EdtRun,
    ): WindowShot =
        when (val selection = selectWindows(indexShowingWindows(Window.getWindows().toList()), screenshot.window)) {
            is WindowSelection.Selected -> captureChosen(selection.windows, screenshot, run)
            is WindowSelection.NoMatch -> WindowShot.NoWindowMatches(selection.showingTitles)
        }

    private fun captureChosen(
        windows: List<IndexedValue<Window>>,
        screenshot: Command.Screenshot,
        run: EdtRun,
    ): WindowShot {
        val chosen = chooseWindowToCapture(windows) ?: return WindowShot.NoWindowMatches(emptyList())
        val tree = readTreeWhenAsked(chosen.index, screenshot, run)
        return captureWithFirstWorkingStep(chosen.value, run).withTree(tree)
    }

    private fun chooseWindowToCapture(windows: List<IndexedValue<Window>>): IndexedValue<Window>? =
        windows.firstOrNull()

    private fun readTreeWhenAsked(
        index: Int,
        screenshot: Command.Screenshot,
        run: EdtRun,
    ): CapturedTree? {
        if (!screenshot.withTree) return null
        return treeCapture.readWindow(index, run)
    }

    private fun captureWithFirstWorkingStep(
        window: Window,
        run: EdtRun,
    ): WindowShot {
        for (step in captureSteps) {
            if (run.isAbandoned) return WindowShot.Abandoned
            val image = step.capture.capture(window) ?: continue
            return WindowShot.Captured(image, step.method, scaleOf(window))
        }
        return WindowShot.OnScreen(screenAreaOf(window))
    }

    internal fun answer(
        shot: WindowShot,
        selector: WindowSelector?,
    ): Outcome =
        when (shot) {
            is WindowShot.Captured -> Outcome.Success(resultOf(shot))
            is WindowShot.OnScreen -> answer(captureScreenArea(shot.area, screenGrabber).withTree(shot.tree), selector)
            is WindowShot.NoWindowMatches -> notFound(closestWindowTitles(shot.showingTitles, selector))
            is WindowShot.Blank -> blankFailure(shot)
            WindowShot.ScreenCaptureTimedOut -> Outcome.Failure(AgentError.Timeout(SCREEN_CAPTURE_TIMEOUT_MESSAGE))
            WindowShot.Abandoned -> Outcome.Failure(AgentError.Timeout(treeCapture.timeoutMessage))
        }

    private fun resultOf(shot: WindowShot.Captured): CommandResult.ScreenshotResult =
        CommandResult.ScreenshotResult(
            pngBase64 = Base64.getEncoder().encodeToString(encodePng(shot.image)),
            width = shot.image.width,
            height = shot.image.height,
            scale = shot.scale,
            method = shot.method,
            tree = shot.tree?.tree,
            isTreeComplete = shot.tree?.isComplete ?: true,
        )

    private fun blankFailure(blank: WindowShot.Blank): Outcome {
        if (blank.canWindowDrawItself) return Outcome.Failure(AgentError.Internal(BLANK_SCREENSHOT_MESSAGE))
        return Outcome.Failure(AgentError.BadRequest(PLAIN_WINDOW_BLANK_MESSAGE))
    }

    private fun notFound(closest: List<String>): Outcome =
        Outcome.Failure(AgentError.NotFound(closest, MissingSubject.WINDOW))
}
