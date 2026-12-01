package dev.cdb.cli.quit

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.DurationText
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.labelOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileLocation
import dev.cdb.protocol.json.toJsonText
import java.nio.file.Files

internal data class QuitSetup(
    val runner: CommandRunner,
    val awaitExit: (Long, Long) -> Boolean,
    val isStderrTerminal: Boolean,
)

internal class QuitCommand(
    private val directory: AppDirectory,
    setup: QuitSetup,
) : AppCommand(name = "quit") {
    private val isStderrTerminal = setup.isStderrTerminal
    private val quitter =
        AppQuitter(
            QuitTools(setup.runner, setup.awaitExit, directory::removeStale, ::isPortFilePresent, ::reportWaiting),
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
            is QuitOutcome.Failed -> exitWith(outcome.failure)
        }
    }

    private fun render(quit: QuitOutcome.Quit): String {
        if (options.json) return QuitPrinter.json(quit).toJsonText()
        return QuitPrinter.text(quit)
    }

    private fun isPortFilePresent(app: PortFile): Boolean =
        Files.exists(PortFileLocation.pathFor(directory.home, app.pid))

    private fun reportWaiting(app: PortFile) {
        if (isStderrTerminal) echo(QuitText.waiting(labelOf(app)), err = true)
    }
}
