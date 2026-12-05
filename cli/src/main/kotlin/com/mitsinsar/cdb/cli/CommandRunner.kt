package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.NoAppContext
import com.mitsinsar.cdb.cli.selection.appsUnreadable
import com.mitsinsar.cdb.cli.selection.noAppContextOf
import com.mitsinsar.cdb.cli.selection.selectionFailure
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.readTimeoutOf
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.client.selection.selectApp
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.wireName
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response

internal data class RunnerSetup(
    val directory: AppDirectory,
    val flagNames: FlagNames,
    val marks: MarkStore,
    val diagnoseNoApp: DiagnoseNoApp = { emptyList() },
)

internal class CommandRunner(
    private val setup: RunnerSetup,
    private val send: (PortFile, Command, Long) -> ClientResult,
) {
    private val directory = setup.directory
    private val flagNames = setup.flagNames

    fun run(
        appQuery: String?,
        command: Command,
    ): RunOutcome = runOnFound(findApp(appQuery)) { app -> sendChecked(app, command) }

    fun run(
        appQuery: String?,
        draft: CommandDraft,
    ): RunOutcome =
        runOnFound(
            findApp(appQuery),
        ) { app -> sendDrafted(DraftedSend(setup, app, draft)) { command -> sendChecked(app, command) } }

    fun runIfSupported(
        appQuery: String?,
        command: Command,
        onAccepted: (PortFile) -> Unit = {},
    ): RunOutcome = runOnFound(findApp(appQuery)) { app -> sendAccepted(app, command, onAccepted) }

    fun runIfSupported(
        appQuery: String?,
        draft: CommandDraft,
    ): RunOutcome =
        runOnFound(
            findApp(appQuery),
        ) { app -> sendDrafted(DraftedSend(setup, app, draft)) { command -> sendAccepted(app, command) } }

    fun runIfSupportedOn(
        app: PortFile,
        command: Command,
        names: FlagNames = flagNames,
    ): RunOutcome = CommandRunner(setup.copy(flagNames = names), send).sendAccepted(app, command)

    fun runIfSupportedWithin(
        app: PortFile,
        command: Command,
        readTimeoutMs: Long,
    ): RunOutcome =
        CommandRunner(setup) { target, sent, _ -> send(target, sent, readTimeoutMs) }.sendAccepted(app, command)

    fun findApp(appQuery: String?): FoundApp =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> {
                foundAppOf(selectApp(running.apps, appQuery), noAppContextOf(directory, running, setup.diagnoseNoApp))
            }

            is RunningApps.Unreadable -> {
                FoundApp.Failed(appsUnreadable(running))
            }
        }

    private fun sendChecked(
        app: PortFile,
        command: Command,
    ): RunOutcome {
        if (requiredFeatures(command).isNotEmpty()) return sendAccepted(app, command)
        return outcomeAfterWaitCheck(sendTo(app, command), { sendTo(app, Command.Info) }, flagNames)
    }

    private fun sendAccepted(
        app: PortFile,
        command: Command,
        onAccepted: (PortFile) -> Unit = {},
    ): RunOutcome {
        val info = sendTo(app, Command.Info)
        val refusal = supportRefusalOf(info, command, flagNames)
        if (refusal != null) return refusal
        onAccepted(app)
        return outcomeAfterWaitCheck(sendTo(app, command), { info }, flagNames)
    }

    private fun sendTo(
        app: PortFile,
        command: Command,
    ): RunOutcome = outcomeOf(SentCommand(app, command), send(app, command, readTimeoutOf(command)), flagNames)
}

private fun runOnFound(
    found: FoundApp,
    sendToApp: (PortFile) -> RunOutcome,
): RunOutcome =
    when (found) {
        is FoundApp.Found -> sendToApp(found.app)
        is FoundApp.Failed -> failed(found.failure)
    }

private fun foundAppOf(
    selection: AppSelection,
    noAppContext: NoAppContext,
): FoundApp =
    when (selection) {
        is AppSelection.Selected -> FoundApp.Found(selection.app)
        is AppSelection.NotSelected -> FoundApp.Failed(selectionFailure(selection, noAppContext))
    }

private data class SentCommand(
    val app: PortFile,
    val command: Command,
)

private fun outcomeOf(
    sent: SentCommand,
    result: ClientResult,
    flagNames: FlagNames,
): RunOutcome =
    when (result) {
        is ClientResult.Refused -> failed(unreachableApp(sent.app, result.reason))
        is ClientResult.Unreachable -> lostAnswerFrom(sent.app, sent.command, result.reason)
        is ClientResult.Answered -> outcomeOfAnswer(sent, result.outcome, flagNames)
    }

private fun outcomeOfAnswer(
    sent: SentCommand,
    outcome: Response.Outcome,
    flagNames: FlagNames,
): RunOutcome =
    when (outcome) {
        is Response.Outcome.Success -> {
            RunOutcome.Succeeded(
                sent.app,
                outcome.result,
                textMatchNoteOf(sent.command, outcome.result),
            )
        }

        is Response.Outcome.Failure -> {
            agentRefused(sent, outcome, flagNames)
        }
    }

private fun agentRefused(
    sent: SentCommand,
    failure: Response.Outcome.Failure,
    flagNames: FlagNames,
): RunOutcome {
    val refusal = AgentRefusal(sent.app, failure.error, sent.command)
    return RunOutcome.Failed(agentFailure(refusal, sent.command, flagNames), refusal)
}

private fun failed(failure: CommandFailure): RunOutcome = RunOutcome.Failed(failure)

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

private fun supportRefusalOf(
    info: RunOutcome,
    command: Command,
    flagNames: FlagNames,
): RunOutcome? {
    if (info !is RunOutcome.Succeeded) return info
    val agentInfo = info.result as? CommandResult.InfoResult ?: return failed(unexpectedResult(info.app))
    val unsupported = unsupportedPartOf(command, agentInfo, flagNames) ?: return null
    return failed(agentTooOld(info.app, unsupported))
}
