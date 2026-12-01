package dev.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.validate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.dump.windowLabel
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.labelOf
import dev.cdb.cli.text.quoted
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.WINDOW_CLOSE_MAX_TIMEOUT_MS
import dev.cdb.protocol.request.WindowSelector

internal const val DEFAULT_WINDOW_CLOSE_TIMEOUT_MS = 5_000L
internal const val WINDOW_CLOSE_TIMEOUT_FLAG = "--timeout"

internal class WindowCloseCommand(
    tools: WindowCloseTools,
) : AppCommand(name = "close") {
    private val closer = WindowCloser(tools)
    private val window by windowOption(WindowChangeText.WINDOW_OPTION_HELP)
    private val timeoutMs by durationOption(
        WINDOW_CLOSE_TIMEOUT_FLAG,
        WindowCloseText.timeoutHelp(DEFAULT_WINDOW_CLOSE_TIMEOUT_MS),
        DEFAULT_WINDOW_CLOSE_TIMEOUT_MS,
    ).validate { millis -> if (millis > WINDOW_CLOSE_MAX_TIMEOUT_MS) fail(WindowCloseText.timeoutTooLong(millis)) }

    override fun help(context: Context): String = WindowCloseText.CLOSE_HELP

    override fun helpEpilog(context: Context): String = WindowCloseText.CLOSE_EXAMPLE

    override fun run() {
        when (val outcome = closer.close(options.app, window, timeoutMs)) {
            is WindowCloseOutcome.Closed -> echo(render(outcome))
            is WindowCloseOutcome.StillOpen -> reportStillOpen(outcome)
            is WindowCloseOutcome.Refused -> exitWith(outcome.failure)
        }
    }

    private fun render(closed: WindowCloseOutcome.Closed): String {
        if (options.json) return WindowChangePrinter.closedJson(closed).toJsonText()
        val window = closed.window ?: return WindowCloseText.closedAppExited(askedWindowText(), labelOf(closed.app))
        return WindowCloseText.closed(windowSubject(window, closed.app))
    }

    private fun reportStillOpen(open: WindowCloseOutcome.StillOpen) {
        if (options.json) echo(WindowChangePrinter.stillOpenJson(open).toJsonText())
        val message = WindowFailureText.stillOpen(open, windowSubject(open.window, open.app))
        exitWith(CommandFailure(ExitCode.CHECK_FAILED, message))
    }

    private fun askedWindowText(): String =
        when (val asked = window) {
            is WindowSelector.ByIndex -> windowLabel(asked.index)
            is WindowSelector.ByTitle -> "window ${quoted(asked.title)}"
            null -> WindowCloseText.ONLY_WINDOW
        }
}
