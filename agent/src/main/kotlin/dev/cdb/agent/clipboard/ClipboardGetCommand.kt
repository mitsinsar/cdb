package dev.cdb.agent.clipboard

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable

internal class ClipboardGetCommand(
    private val access: ClipboardAccess,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome =
        access
            .call { clipboard -> clipboard.contents()?.let(::stringOf) }
            .toOutcome(access) { text -> CommandResult.ClipboardText(text) }

    private fun stringOf(contents: Transferable): String? {
        if (!contents.isDataFlavorSupported(DataFlavor.stringFlavor)) return null
        return contents.getTransferData(DataFlavor.stringFlavor) as? String
    }
}
