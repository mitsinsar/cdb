package com.mitsinsar.cdb.cli.quit

import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.duration.durationOption
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.toJsonText

internal data class QuitSetup(
    val runner: CommandRunner,
    val awaitExit: (Long, Long) -> Boolean,
    val clock: () -> Long,
    val isStderrTerminal: Boolean,
)

internal class QuitCommand(
    private val directory: AppDirectory,
    setup: QuitSetup,
) : AppCommand(name = "quit") {
    private val isStderrTerminal = setup.isStderrTerminal
    private val quitter =
        AppQuitter(
            QuitTools(
                setup.runner,
                setup.awaitExit,
                setup.clock,
                directory::removeStale,
                directory::hasPortFile,
                ::reportWaiting,
            ),
        )
    private val timeoutMs by durationOption(
        QUIT_TIMEOUT_FLAG,
        QuitText.timeoutHelp(DEFAULT_QUIT_TIMEOUT_MS, DurationText.CLI_FORMAT),
        DEFAULT_QUIT_TIMEOUT_MS,
    )

    override fun help(context: Context): String = QuitText.HELP

    override fun helpEpilog(context: Context): String = QuitText.EXAMPLE

    override fun run() {
        when (val outcome = quitter.quit(options.app, timeoutMs)) {
            is QuitOutcome.Quit -> echo(render(outcome))
            is QuitOutcome.NoWindow -> exitWith(QuitPrinter.noWindow(outcome))
            is QuitOutcome.StillRunning -> exitWith(QuitPrinter.stillRunning(outcome))
            is QuitOutcome.KeptRunning -> exitKeptRunning(outcome)
            is QuitOutcome.Failed -> exitWith(outcome.failure)
        }
    }

    private fun render(quit: QuitOutcome.Quit): String {
        if (options.json) return QuitPrinter.json(quit).toJsonText()
        return QuitPrinter.text(quit)
    }

    private fun exitKeptRunning(outcome: QuitOutcome.KeptRunning): Nothing {
        if (options.json) echo(QuitPrinter.keptRunningJson(outcome).toJsonText())
        exitWith(QuitPrinter.keptRunning(outcome))
    }

    private fun reportWaiting(app: PortFile) {
        if (isStderrTerminal) echo(QuitText.waiting(labelOf(app)), err = true)
    }
}
