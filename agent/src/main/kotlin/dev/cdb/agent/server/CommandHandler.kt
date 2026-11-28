package dev.cdb.agent.server

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.Response.Outcome

fun interface CommandHandler {
    fun handle(command: Command): Outcome
}
