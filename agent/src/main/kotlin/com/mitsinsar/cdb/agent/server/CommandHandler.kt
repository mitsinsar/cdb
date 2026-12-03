package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal fun interface CommandHandler {
    fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome
}
