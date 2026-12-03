package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.AgentErrorText
import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.response.CommandResult

internal sealed interface InspectableApp {
    data class Ready(
        val pinnedQuery: String,
        val app: PortFile,
    ) : InspectableApp

    data class Refused(
        val failure: CommandFailure,
    ) : InspectableApp
}

internal fun checkInspectable(
    runner: CommandRunner,
    appQuery: String?,
): InspectableApp =
    when (val outcome = typedOutcomeOf<CommandResult.InfoResult>(runner.run(appQuery, Command.Info))) {
        is TypedOutcome.Failed -> InspectableApp.Refused(outcome.failure)
        is TypedOutcome.Answered -> readyUnlessTooOld(outcome.answer, appQuery)
    }

private fun readyUnlessTooOld(
    answer: AppAnswer<CommandResult.InfoResult>,
    appQuery: String?,
): InspectableApp {
    val app = answer.app
    if (FEATURE_SCREENSHOT_TREE !in answer.result.features) return InspectableApp.Refused(agentTooOld(app))
    return InspectableApp.Ready(appQuery ?: app.name, app)
}

private fun agentTooOld(app: PortFile): CommandFailure =
    CommandFailure(
        ExitCode.NO_APP,
        AgentErrorText.agentTooOld(CliText.appLabel(app.name, app.pid), INSPECT_FEATURE_NAME),
    )
