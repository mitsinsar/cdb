package com.mitsinsar.cdb.agent.startup

import com.mitsinsar.cdb.agent.info.InfoAnnouncement
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal val emptyTreeBeforeUiStart: Outcome =
    Outcome.Success(CommandResult.TreeResult(windows = emptyList(), hasTestTags = false, isComplete = true))

internal val noWindowBeforeUiStart: Outcome =
    Outcome.Failure(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.WINDOW))

internal val noWindowsBeforeUiStart: Outcome = Outcome.Success(CommandResult.WindowList(windows = emptyList()))

internal val quitBeforeUiStart: Outcome = Outcome.Success(CommandResult.QuitRequested(closedWindows = 0))

internal fun infoBeforeUiStart(announcement: InfoAnnouncement): Outcome =
    Outcome.Success(
        CommandResult.InfoResult(
            announcement.agentVersion,
            windowCount = 0,
            commands = announcement.commands,
            isUiStarted = false,
            features = announcement.features,
        ),
    )
