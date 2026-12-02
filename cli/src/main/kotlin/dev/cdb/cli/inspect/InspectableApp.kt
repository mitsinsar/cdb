package dev.cdb.cli.inspect

import dev.cdb.cli.AgentErrorText
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import dev.cdb.protocol.response.CommandResult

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
