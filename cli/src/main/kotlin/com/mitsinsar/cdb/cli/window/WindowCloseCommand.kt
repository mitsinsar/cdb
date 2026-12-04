package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.validate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.dialog.CLI_FILE_DIALOG_NAMES
import com.mitsinsar.cdb.cli.duration.durationOption
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.WINDOW_CLOSE_MAX_TIMEOUT_MS

internal const val DEFAULT_WINDOW_CLOSE_TIMEOUT_MS = 5_000L
internal const val WINDOW_CLOSE_TIMEOUT_FLAG = "--timeout"

internal class WindowCloseCommand(
    directory: AppDirectory,
    setup: WindowCommandSetup,
) : AppCommand(name = "close") {
    private val isStderrTerminal = setup.isStderrTerminal
    private val closer =
        WindowCloser(
            WindowCloseTools(
                setup.runner,
                setup.awaitExit,
                directory::hasPortFile,
                directory::removeStale,
                ::reportWaiting,
                CLI_FILE_DIALOG_NAMES,
            ),
        )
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
        return closedText(closed, window)
    }

    private fun reportWaiting(app: PortFile) {
        if (isStderrTerminal) echo(WindowCloseText.waiting(windowNameOf(window), labelOf(app)), err = true)
    }

    private fun reportStillOpen(open: WindowCloseOutcome.StillOpen) {
        if (options.json) echo(WindowChangePrinter.stillOpenJson(open).toJsonText())
        exitWith(stillOpenFailure(open))
    }
}
