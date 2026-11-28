package dev.cdb.agent.screenshot

import dev.cdb.agent.edt.EdtRun
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.tree.WindowSelection
import dev.cdb.agent.tree.closestWindowTitles
import dev.cdb.agent.tree.indexShowingWindows
import dev.cdb.agent.tree.selectWindows
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome
import java.awt.Window
import java.awt.image.BufferedImage
import java.util.Base64

internal const val BLANK_SCREENSHOT_MESSAGE = "screenshot blank; on macOS grant Screen Recording to the app's process"

internal class ScreenshotCommand(
    private val edtRunner: EdtRunner,
    private val captureSteps: List<CaptureStep>,
) : CommandHandler {
    override fun handle(command: Command): Outcome {
        val selector = (command as Command.Screenshot).window
        return edtRunner
            .run { run ->
                captureSelectedWindow(selector, run)
            }.toOutcome(edtRunner.timeoutMessage) { shot ->
                answer(shot, selector)
            }
    }

    private fun captureSelectedWindow(
        selector: WindowSelector?,
        run: EdtRun,
    ): WindowShot =
        when (val selection = selectWindows(indexShowingWindows(Window.getWindows().toList()), selector)) {
            is WindowSelection.Selected -> captureChosen(selection.windows, run)
            is WindowSelection.NoMatch -> WindowShot.NoWindowMatches(selection.showingTitles)
        }

    private fun captureChosen(
        windows: List<IndexedValue<Window>>,
        run: EdtRun,
    ): WindowShot {
        val window = chooseWindowToCapture(windows) ?: return WindowShot.NoWindowMatches(emptyList())
        return captureWithFirstWorkingStep(window, run)
    }

    private fun chooseWindowToCapture(windows: List<IndexedValue<Window>>): Window? = windows.firstOrNull()?.value

    private fun captureWithFirstWorkingStep(
        window: Window,
        run: EdtRun,
    ): WindowShot {
        for (step in captureSteps) {
            if (run.isAbandoned) return WindowShot.Abandoned
            val image = step.capture.capture(window)
            if (image != null && !isBlank(image)) return WindowShot.Captured(image, step.method, scaleOf(window))
        }
        return WindowShot.Blank
    }

    private fun answer(
        shot: WindowShot,
        selector: WindowSelector?,
    ): Outcome =
        when (shot) {
            is WindowShot.Captured -> Outcome.Success(resultOf(shot))
            is WindowShot.NoWindowMatches -> notFound(closestWindowTitles(shot.showingTitles, selector))
            WindowShot.Blank -> Outcome.Failure(AgentError.Internal(BLANK_SCREENSHOT_MESSAGE))
            WindowShot.Abandoned -> Outcome.Failure(AgentError.Timeout(edtRunner.timeoutMessage))
        }

    private fun resultOf(shot: WindowShot.Captured): CommandResult.ScreenshotResult =
        CommandResult.ScreenshotResult(
            pngBase64 = Base64.getEncoder().encodeToString(encodePng(shot.image)),
            width = shot.image.width,
            height = shot.image.height,
            scale = shot.scale,
            method = shot.method,
        )

    private fun notFound(closest: List<String>): Outcome =
        Outcome.Failure(AgentError.NotFound(closest, MissingSubject.WINDOW))
}

private sealed interface WindowShot {
    data class Captured(
        val image: BufferedImage,
        val method: CaptureMethod,
        val scale: Double,
    ) : WindowShot

    data class NoWindowMatches(
        val showingTitles: List<String>,
    ) : WindowShot

    data object Blank : WindowShot

    data object Abandoned : WindowShot
}
