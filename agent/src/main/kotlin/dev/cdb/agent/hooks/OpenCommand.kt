package dev.cdb.agent.hooks

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.input.RecompositionWait
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.throwableText
import dev.cdb.agent.tree.CLOSEST_LIMIT
import dev.cdb.agent.tree.rankClosest
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.OpenTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.FailedHook
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome
import java.net.URI
import java.net.URISyntaxException
import java.util.Collections

internal class OpenCommand(
    private val lookup: AppHooksLookup,
    private val edtRunner: EdtRunner,
    private val recompositionWait: RecompositionWait,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val target = (command as Command.Open).target
        return lookup.find().toOutcome { hooks, _ -> open(target, hooks) }
    }

    private fun open(
        target: OpenTarget,
        hooks: AppHooks,
    ): Outcome =
        when (target) {
            is OpenTarget.Route -> openRoute(target, hooks.routes)
            is OpenTarget.Link -> openLink(target.link, hooks.linkHandler)
        }

    private fun openRoute(
        route: OpenTarget.Route,
        handlers: List<NamedHandler>,
    ): Outcome {
        val handler =
            handlers.firstOrNull { candidate -> candidate.name == route.name }
                ?: return routeNotFound(route.name, handlers)
        val parameters = Collections.unmodifiableMap(LinkedHashMap(route.parameters))
        return runSettled(FailedHook.Route(route.name)) { handler.handler.accept(parameters) }
    }

    private fun routeNotFound(
        name: String,
        handlers: List<NamedHandler>,
    ): Outcome {
        val closest = rankClosest(handlers.map { handler -> handler.name }, name, CLOSEST_LIMIT)
        return Outcome.Failure(AgentError.NotFound(closest = closest, subject = MissingSubject.ROUTE))
    }

    private fun openLink(
        link: String,
        linkHandler: LinkHandler,
    ): Outcome {
        val uri =
            try {
                URI(link)
            } catch (error: URISyntaxException) {
                return Outcome.Failure(AgentError.BadRequest("$link is not a link: ${error.reason}"))
            }
        val handler = linkHandler as? LinkHandler.Registered ?: return noLinkHandler
        return runSettled(FailedHook.Link(link)) { handler.handler.accept(uri) }
    }

    // Recomposition is awaited only after a handler that finished: one still running holds the UI thread.
    private fun runSettled(
        hook: FailedHook,
        handler: () -> Unit,
    ): Outcome {
        val mark = recompositionWait.mark()
        return when (val outcome = edtRunner.run { handler() }) {
            is EdtOutcome.Done -> {
                recompositionWait.awaitRecompositionSince(mark)
                Outcome.Success(CommandResult.Opened)
            }

            EdtOutcome.TimedOut -> {
                Outcome.Failure(AgentError.Timeout(edtRunner.timeoutMessage))
            }

            is EdtOutcome.Failed -> {
                Outcome.Failure(AgentError.HookFailed(hook, throwableText(outcome.error)))
            }
        }
    }
}

private val noLinkHandler: Outcome =
    Outcome.Failure(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.LINK_HANDLER))
