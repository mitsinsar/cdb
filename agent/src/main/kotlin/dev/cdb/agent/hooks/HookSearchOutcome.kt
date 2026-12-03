package dev.cdb.agent.hooks

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response.Outcome

private val noHooks = AppHooks(emptyList(), emptyList(), LinkHandler.None)

internal fun HookSearch.toOutcome(answer: (hooks: AppHooks, hasHooks: Boolean) -> Outcome): Outcome =
    when (this) {
        is HookSearch.Found -> answer(hooks, true)
        HookSearch.Absent -> answer(noHooks, false)
        is HookSearch.Unreadable -> Outcome.Failure(AgentError.Internal(reason))
        is HookSearch.UiThreadTimedOut -> Outcome.Failure(AgentError.Timeout(message))
    }
