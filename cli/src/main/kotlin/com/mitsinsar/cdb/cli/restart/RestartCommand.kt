package com.mitsinsar.cdb.cli.restart

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.environment.EnvironmentFlags
import com.mitsinsar.cdb.cli.kill.IdentityCheck
import com.mitsinsar.cdb.cli.kill.KillTools
import com.mitsinsar.cdb.cli.launch.LaunchCommandSetup
import com.mitsinsar.cdb.cli.launch.LaunchContext
import com.mitsinsar.cdb.cli.launch.LauncherSetup
import com.mitsinsar.cdb.cli.launch.stageReportingLauncherFor
import com.mitsinsar.cdb.cli.launchrecord.LaunchLookup
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.json.toJsonText

internal class RestartCommand(
    private val directory: AppDirectory,
    private val launchSetup: LaunchCommandSetup,
    private val killTools: KillTools,
) : AppCommand(name = "restart", appHelp = RestartText.APP_HELP) {
    private val flags by RestartFlags()
    private val environmentFlags by EnvironmentFlags()

    override fun help(context: Context): String = RestartText.HELP

    override fun helpEpilog(context: Context): String = RestartText.EXAMPLE

    override fun run() {
        when (val outcome = Restarter(restartTools()).restart(target(), flags.settings(environmentFlags.given()))) {
            is RestartOutcome.Restarted -> echo(render(outcome))
            is RestartOutcome.Failed -> exitWith(outcome.failure)
        }
    }

    private fun target(): RestartTarget {
        val lookup = LaunchLookup(directory, launchSetup.records, launchSetup.diagnoseNoApp)
        return restartTargetFor(lookup, options.app)
    }

    private fun restartTools(): RestartTools {
        val launcherSetup = LauncherSetup(directory, launchSetup.askInfo, launchSetup.environment, ::warn)
        val launcher = stageReportingLauncherFor(launcherSetup)
        return RestartTools(
            identityCheck = IdentityCheck(killTools.findProcess, killTools.askInfo)::check,
            stop = killTools.stopper::stopVerified,
            launch = launcher::launch,
            store = launchSetup.records,
            contextFor = ::contextFor,
            warn = ::warn,
        )
    }

    private fun contextFor(record: LaunchRecord): LaunchContext =
        restartContextOf(launchSetup.environment, directory.home, record)

    private fun render(restarted: RestartOutcome.Restarted): String {
        if (options.json) return RestartPrinter.json(restarted).toJsonText()
        return RestartPrinter.text(restarted)
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }
}
