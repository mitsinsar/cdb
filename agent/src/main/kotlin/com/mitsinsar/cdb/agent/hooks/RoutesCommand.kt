package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class RoutesCommand(
    private val lookup: AppHooksLookup,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome =
        lookup.find().toOutcome { hooks, hasHooks ->
            val routeNames = hooks.routes.map { route -> route.name }
            val handlesLinks = hooks.linkHandler is LinkHandler.Registered
            Outcome.Success(CommandResult.Routes(routeNames, handlesLinks, hasHooks))
        }
}
