package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.labelOf
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.cli.window.DEFAULT_WINDOW_CLOSE_TIMEOUT_MS
import dev.cdb.cli.window.WindowChangeOutcome
import dev.cdb.cli.window.WindowChangePrinter
import dev.cdb.cli.window.WindowCloseOutcome
import dev.cdb.cli.window.WindowCloser
import dev.cdb.cli.window.WindowText
import dev.cdb.cli.window.WindowsPrinter
import dev.cdb.cli.window.closedText
import dev.cdb.cli.window.showingWindowsOf
import dev.cdb.cli.window.stillOpenFailure
import dev.cdb.cli.window.windowChangeOutcomeOf
import dev.cdb.cli.window.withModalCause
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.WindowAction
import dev.cdb.mcp.tools.cdb.WindowRequest
import dev.cdb.mcp.tools.cdb.WindowsRequest
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.WindowResult

internal fun listWindows(
    request: WindowsRequest,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.runIfSupported(request.app, Command.ListWindows)
    return typedOutcomeOf<CommandResult.WindowList>(outcome).toAnswer { answer ->
        succeeded(windowsText(answer), WindowsPrinter.json(answer.app, answer.result.windows))
    }
}

internal fun changeWindow(
    request: WindowRequest,
    runner: CommandRunner,
): ToolAnswer {
    val change = changeOf(request)
    val outcome = runner.runIfSupported(request.app, Command.ChangeWindow(windowOf(request.window), change))
    return typedOutcomeOf<WindowResult>(outcome).toAnswer { answer ->
        val checked = windowChangeOutcomeOf(answer, change)
        changeAnswer(withModalCause(checked, change) { app -> showingWindowsOf(runner, app) })
    }
}

internal fun closeWindow(
    request: WindowRequest,
    closer: WindowCloser,
): ToolAnswer {
    val window = windowOf(request.window)
    val timeoutMs = request.timeoutMs ?: DEFAULT_WINDOW_CLOSE_TIMEOUT_MS
    return when (val outcome = closer.close(request.app, window, timeoutMs)) {
        is WindowCloseOutcome.Closed -> succeeded(closedText(outcome, window), WindowChangePrinter.closedJson(outcome))
        is WindowCloseOutcome.StillOpen -> failedWith(stillOpenFailure(outcome))
        is WindowCloseOutcome.Refused -> failedWith(outcome.failure)
    }
}

private fun windowsText(answer: AppAnswer<CommandResult.WindowList>): String {
    val windows = answer.result.windows
    if (windows.isEmpty()) return WindowText.noShowingWindow(labelOf(answer.app))
    return WindowsPrinter.text(windows)
}

private fun changeAnswer(outcome: WindowChangeOutcome): ToolAnswer =
    when (outcome) {
        is WindowChangeOutcome.Changed -> succeeded(outcome.text, WindowChangePrinter.json(outcome.app, outcome.window))
        is WindowChangeOutcome.NotAsAsked -> ToolAnswer.Failed(outcome.message)
        is WindowChangeOutcome.Failed -> failedWith(outcome.failure)
    }

private fun changeOf(request: WindowRequest): WindowChange =
    when (request.action) {
        WindowAction.FOCUS -> WindowChange.Focus
        WindowAction.MOVE -> moveOf(request)
        WindowAction.RESIZE -> resizeOf(request)
        WindowAction.MINIMISE -> WindowChange.Minimise
        WindowAction.RESTORE -> WindowChange.Restore
        WindowAction.CLOSE -> error("A close reached the change path of the window tool")
    }

private fun moveOf(request: WindowRequest): WindowChange.Move {
    val position = checkNotNull(request.position) { "A move without a position reached the window tool" }
    return WindowChange.Move(position.x, position.y)
}

private fun resizeOf(request: WindowRequest): WindowChange.Resize {
    val size = checkNotNull(request.size) { "A resize without a size reached the window tool" }
    return WindowChange.Resize(size.width, size.height)
}
