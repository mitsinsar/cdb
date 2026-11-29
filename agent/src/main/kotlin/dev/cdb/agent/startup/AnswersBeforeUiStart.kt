package dev.cdb.agent.startup

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome

internal val emptyTreeBeforeUiStart: Outcome =
    Outcome.Success(CommandResult.TreeResult(windows = emptyList(), hasTestTags = false, isComplete = true))

internal val noWindowBeforeUiStart: Outcome =
    Outcome.Failure(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.WINDOW))

internal fun infoBeforeUiStart(
    agentVersion: String,
    commands: List<String>,
): Outcome =
    Outcome.Success(
        CommandResult.InfoResult(agentVersion, windowCount = 0, commands = commands, isUiStarted = false),
    )
