package dev.cdb.cli

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.selection.AppSelection
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.cli.selection.noAppRunning
import dev.cdb.cli.selection.noMatchingApp
import dev.cdb.cli.selection.selectApp
import dev.cdb.cli.selection.severalAppsRunning
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.Response

internal class CommandRunner(
    private val directory: AppDirectory,
    private val send: (PortFile, Command) -> ClientResult,
) {
    fun run(
        appQuery: String?,
        command: Command,
    ): RunOutcome =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> runOnSelected(selectApp(running.apps, appQuery), command)
            is RunningApps.Unreadable -> RunOutcome.Failed(appsUnreadable(running))
        }

    private fun runOnSelected(
        selection: AppSelection,
        command: Command,
    ): RunOutcome =
        when (selection) {
            is AppSelection.Selected -> outcomeOf(selection.app, command, send(selection.app, command))
            AppSelection.NoneRunning -> RunOutcome.Failed(noAppRunning(directory.home))
            is AppSelection.NoMatch -> RunOutcome.Failed(noMatchingApp(selection))
            is AppSelection.SeveralRunning -> RunOutcome.Failed(severalAppsRunning(selection))
        }

    private fun outcomeOf(
        app: PortFile,
        command: Command,
        result: ClientResult,
    ): RunOutcome =
        when (result) {
            is ClientResult.Refused -> RunOutcome.Failed(unreachableApp(app, result.reason))
            is ClientResult.Unreachable -> RunOutcome.Failed(unreachableApp(app, result.reason))
            is ClientResult.Answered -> outcomeOfAnswer(app, command, result.outcome)
        }

    private fun outcomeOfAnswer(
        app: PortFile,
        command: Command,
        outcome: Response.Outcome,
    ): RunOutcome =
        when (outcome) {
            is Response.Outcome.Success -> RunOutcome.Succeeded(app, outcome.result)
            is Response.Outcome.Failure -> RunOutcome.Failed(agentFailure(app, command, outcome.error))
        }
}
