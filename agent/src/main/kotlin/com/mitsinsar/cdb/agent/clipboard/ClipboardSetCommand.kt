package com.mitsinsar.cdb.agent.clipboard

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.awt.datatransfer.StringSelection

internal class ClipboardSetCommand(
    private val access: ClipboardAccess,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val text = (command as Command.ClipboardSet).text
        return when (val written = access.call { clipboard -> clipboard.replace(StringSelection(text)) }) {
            is ClipboardCall.Failed -> Outcome.Failure(clipboardWriteFailed(written.error))
            else -> written.toOutcome(access) { CommandResult.ClipboardWritten }
        }
    }
}
