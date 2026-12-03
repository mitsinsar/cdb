package dev.cdb.agent.hooks

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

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
