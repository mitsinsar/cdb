package dev.cdb.agent.server

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.Response.Outcome

internal fun interface CommandHandler {
    fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome
}
