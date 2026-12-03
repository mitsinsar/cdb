package com.mitsinsar.cdb.agent.hooks

internal sealed interface HookSearch {
    data class Found(
        val hooks: AppHooks,
    ) : HookSearch

    data object Absent : HookSearch

    data class Unreadable(
        val reason: String,
    ) : HookSearch

    data class UiThreadTimedOut(
        val message: String,
    ) : HookSearch
}
