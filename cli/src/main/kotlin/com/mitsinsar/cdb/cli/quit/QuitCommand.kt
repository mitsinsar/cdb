package com.mitsinsar.cdb.cli.quit

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.duration.durationOption
import com.mitsinsar.cdb.cli.kill.KillReport
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.toJsonText

internal data class QuitSetup(
    val runner: CommandRunner,
    val awaitExit: (Long, Long) -> Boolean,
    val clock: () -> Long,
    val isStderrTerminal: Boolean,
    val stop: (PortFile) -> KillReport,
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
                setup.stop,
            ),
        )
    private val timeoutMs by durationOption(
        QUIT_TIMEOUT_FLAG,
        QuitText.timeoutHelp(DEFAULT_QUIT_TIMEOUT_MS, DurationText.CLI_FORMAT),
        DEFAULT_QUIT_TIMEOUT_MS,
    )

    private val isForced by option(QUIT_FORCE_FLAG, help = QuitText.FORCE_HELP).flag()

    override fun help(context: Context): String = QuitText.HELP

    override fun helpEpilog(context: Context): String = QuitText.EXAMPLE

    override fun run() {
        when (val outcome = quitOutcome()) {
            is QuitOutcome.Quit -> echo(render(outcome))
            is QuitOutcome.Forced -> echo(renderForced(outcome))
            is QuitOutcome.ForcedAtTimeout -> echo(renderForcedAtTimeout(outcome))
            is QuitOutcome.NoWindow -> exitWith(QuitPrinter.noWindow(outcome, CLI_QUIT_NAMES))
            is QuitOutcome.StillRunning -> exitWith(QuitPrinter.stillRunning(outcome, CLI_QUIT_NAMES))
            is QuitOutcome.KeptRunning -> exitKeptRunning(outcome)
            is QuitOutcome.Failed -> exitWith(outcome.failure)
        }
    }

    private fun quitOutcome(): QuitOutcome {
        if (isForced) return quitter.quitForced(options.app, timeoutMs)
        return quitter.quit(options.app, timeoutMs)
    }

    private fun renderForced(forced: QuitOutcome.Forced): String {
        if (options.json) return ForcedQuitPrinter.json(forced).toJsonText()
        return ForcedQuitPrinter.text(forced)
    }

    private fun renderForcedAtTimeout(forced: QuitOutcome.ForcedAtTimeout): String {
        if (options.json) return ForcedQuitPrinter.timeoutJson(forced).toJsonText()
        return ForcedQuitPrinter.timeoutText(forced)
    }

    private fun render(quit: QuitOutcome.Quit): String {
        if (options.json) return QuitPrinter.json(quit).toJsonText()
        return QuitPrinter.text(quit)
    }

    private fun exitKeptRunning(outcome: QuitOutcome.KeptRunning): Nothing {
        if (options.json) echo(QuitPrinter.keptRunningJson(outcome).toJsonText())
        exitWith(QuitPrinter.keptRunning(outcome, CLI_QUIT_NAMES))
    }

    private fun reportWaiting(app: PortFile) {
        if (isStderrTerminal) echo(QuitText.waiting(labelOf(app)), err = true)
    }
}
