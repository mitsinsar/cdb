package dev.cdb.cli.restart

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.kill.IdentityCheck
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchCommandSetup
import dev.cdb.cli.launch.LaunchContext
import dev.cdb.cli.launch.LaunchOutcomeText
import dev.cdb.cli.launch.LaunchStage
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.launch.launchContextOf
import dev.cdb.cli.launch.launcherFor
import dev.cdb.cli.launchrecord.LaunchRecord
import dev.cdb.cli.launchrecord.LaunchSearch
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.protocol.json.toJsonText
import java.nio.file.Path

internal class RestartCommand(
    private val directory: AppDirectory,
    private val launchSetup: LaunchCommandSetup,
    private val killTools: KillTools,
) : AppCommand(name = "restart", appHelp = RestartText.APP_HELP) {
    private val flags by RestartFlags()

    override fun help(context: Context): String = RestartText.HELP

    override fun helpEpilog(context: Context): String = RestartText.EXAMPLE

    override fun run() {
        when (val outcome = Restarter(restartTools()).restart(target(), flags.settings())) {
            is RestartOutcome.Restarted -> echo(render(outcome))
            is RestartOutcome.Failed -> exitWith(outcome.failure)
        }
    }

    private fun target(): RestartTarget {
        val running =
            when (val apps = readRunningApps(directory)) {
                is RunningApps.Listed -> apps.apps
                is RunningApps.Unreadable -> exitWith(appsUnreadable(apps))
            }
        return chooseRestartTarget(LaunchSearch(running, launchSetup.records.list(), options.app), directory.home)
    }

    private fun restartTools(): RestartTools {
        val launcherSetup = LauncherSetup(directory, launchSetup.askInfo, launchSetup.environment, ::warn)
        val launcher = launcherFor(launcherSetup, ::reportStage)
        return RestartTools(
            identityCheck = IdentityCheck(killTools.findProcess, killTools.askInfo)::check,
            stop = killTools.stopper::stopVerified,
            launch = launcher::launch,
            store = launchSetup.records,
            contextFor = ::contextFor,
            warn = ::warn,
        )
    }

    private fun contextFor(record: LaunchRecord): LaunchContext {
        val context = launchContextOf(launchSetup.environment, directory.home)
        return context.copy(workingDirectory = Path.of(record.workingDirectory))
    }

    private fun render(restarted: RestartOutcome.Restarted): String {
        if (options.json) return RestartPrinter.json(restarted).toJsonText()
        return RestartPrinter.text(restarted)
    }

    private fun reportStage(stage: LaunchStage) {
        if (launchSetup.environment.isStderrTerminal) warn(LaunchOutcomeText.waitingFor(stage))
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }
}
