package dev.cdb.cli

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.RunningApps
import dev.cdb.cli.discovery.readRunningApps
import dev.cdb.cli.selection.AppSelection
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.cli.selection.selectApp
import dev.cdb.cli.selection.selectionFailure
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.wireName
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response

internal class CommandRunner(
    private val directory: AppDirectory,
    private val flagNames: FlagNames,
    private val send: (PortFile, Command, Long) -> ClientResult,
) {
    fun run(
        appQuery: String?,
        command: Command,
    ): RunOutcome {
        if (requiredFeatures(command).isNotEmpty()) return runIfSupported(appQuery, command)
        return runOnApp(appQuery) { app -> sendTo(app, command) }
    }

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
            is AppSelection.NotSelected -> RunOutcome.Failed(selectionFailure(selection, directory.home))
        }

    private fun sendIfSupported(
        app: PortFile,
        command: Command,
    ): RunOutcome {
        val info = sendTo(app, Command.Info)
        if (info !is RunOutcome.Succeeded) return info
        val agentInfo = info.result as? CommandResult.InfoResult ?: return failed(unexpectedResult(app))
        val unsupported = unsupportedPartOf(command, agentInfo, flagNames) ?: return sendTo(app, command)
        return failed(agentTooOld(app, unsupported))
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
            is ClientResult.Unreachable -> lostAnswerFrom(app, command, result.reason)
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
    ): RunOutcome {
        val refusal = AgentRefusal(app, failure.error)
        return RunOutcome.Failed(agentFailure(refusal, command, flagNames), refusal)
    }

    private fun failed(failure: CommandFailure): RunOutcome = RunOutcome.Failed(failure)
}

private fun lostAnswerFrom(
    app: PortFile,
    command: Command,
    reason: String,
): RunOutcome = RunOutcome.Failed(unreachableApp(app, reason), lostAnswer = LostAnswer(app, command))

private fun agentTooOld(
    app: PortFile,
    unsupported: String,
): CommandFailure =
    CommandFailure(ExitCode.NO_APP, AgentErrorText.agentTooOld(CliText.appLabel(app.name, app.pid), unsupported))

private fun unsupportedPartOf(
    command: Command,
    agentInfo: CommandResult.InfoResult,
    flagNames: FlagNames,
): String? {
    if (command.wireName !in agentInfo.commands) return command.wireName
    val missingFeature = requiredFeatures(command).firstOrNull { feature -> feature !in agentInfo.features }
    return missingFeature?.let { feature -> flagNameFor(feature, flagNames) }
}
