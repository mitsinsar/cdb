package dev.cdb.cli

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.client.REQUEST_TIMEOUT_MS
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
import dev.cdb.protocol.request.wireName
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response

// The agent's last check before it answers a timed-out wait can take two of its 5 s UI-thread timeouts (finding
// Compose's class loader, then reading the windows), so the answer may arrive up to 10 s after the wait's timeout.
internal const val WAIT_ANSWER_MARGIN_MS = 15_000L

internal class CommandRunner(
    private val directory: AppDirectory,
    private val send: (PortFile, Command, Long) -> ClientResult,
) {
    fun run(
        appQuery: String?,
        command: Command,
    ): RunOutcome = runOnApp(appQuery) { app -> sendTo(app, command) }

    fun runIfSupported(
        appQuery: String?,
        command: Command,
    ): RunOutcome = runOnApp(appQuery) { app -> sendIfSupported(app, command) }

    private fun runOnApp(
        appQuery: String?,
        sendToApp: (PortFile) -> RunOutcome,
    ): RunOutcome =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> runOnSelected(selectApp(running.apps, appQuery), sendToApp)
            is RunningApps.Unreadable -> RunOutcome.Failed(appsUnreadable(running))
        }

    private fun runOnSelected(
        selection: AppSelection,
        sendToApp: (PortFile) -> RunOutcome,
    ): RunOutcome =
        when (selection) {
            is AppSelection.Selected -> sendToApp(selection.app)
            AppSelection.NoneRunning -> RunOutcome.Failed(noAppRunning(directory.home))
            is AppSelection.NoMatch -> RunOutcome.Failed(noMatchingApp(selection))
            is AppSelection.SeveralRunning -> RunOutcome.Failed(severalAppsRunning(selection))
        }

    private fun sendIfSupported(
        app: PortFile,
        command: Command,
    ): RunOutcome {
        val info = sendTo(app, Command.Info)
        if (info !is RunOutcome.Succeeded) return info
        val commands = (info.result as? CommandResult.InfoResult)?.commands ?: return failed(unexpectedResult(app))
        if (command.wireName !in commands) return failed(unsupportedCommand(app, command.wireName))
        return sendTo(app, command)
    }

    private fun sendTo(
        app: PortFile,
        command: Command,
    ): RunOutcome = outcomeOf(app, command, send(app, command, readTimeoutOf(command)))

    private fun outcomeOf(
        app: PortFile,
        command: Command,
        result: ClientResult,
    ): RunOutcome =
        when (result) {
            is ClientResult.Refused -> failed(unreachableApp(app, result.reason))
            is ClientResult.Unreachable -> failed(unreachableApp(app, result.reason))
            is ClientResult.Answered -> outcomeOfAnswer(app, command, result.outcome)
        }

    private fun outcomeOfAnswer(
        app: PortFile,
        command: Command,
        outcome: Response.Outcome,
    ): RunOutcome =
        when (outcome) {
            is Response.Outcome.Success -> RunOutcome.Succeeded(app, outcome.result)
            is Response.Outcome.Failure -> agentRefused(app, command, outcome)
        }

    private fun agentRefused(
        app: PortFile,
        command: Command,
        failure: Response.Outcome.Failure,
    ): RunOutcome = RunOutcome.Failed(agentFailure(app, command, failure.error), AgentRefusal(app, failure.error))

    private fun failed(failure: CommandFailure): RunOutcome = RunOutcome.Failed(failure)
}

private fun readTimeoutOf(command: Command): Long {
    if (command !is Command.Wait) return REQUEST_TIMEOUT_MS
    if (command.timeoutMs > Long.MAX_VALUE - WAIT_ANSWER_MARGIN_MS) return Long.MAX_VALUE
    return command.timeoutMs + WAIT_ANSWER_MARGIN_MS
}

private fun unsupportedCommand(
    app: PortFile,
    commandName: String,
): CommandFailure =
    CommandFailure(ExitCode.NO_APP, AgentErrorText.agentTooOld(CliText.appLabel(app.name, app.pid), commandName))
