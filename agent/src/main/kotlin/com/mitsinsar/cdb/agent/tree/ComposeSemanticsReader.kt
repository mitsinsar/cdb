package com.mitsinsar.cdb.agent.tree

import javax.accessibility.Accessible

internal class ComposeSemanticsReader : SemanticsReader {
    @Volatile
    private var lookup: SemanticsLookup = SemanticsLookup.NotTried

    // Only a Compose node tries the lookup, so a window with no Compose content leaves it untried, not failed.
    override val isSemanticsUnavailable: Boolean
        get() = lookup == SemanticsLookup.Unavailable

    override fun read(accessible: Accessible): NodeSemantics {
        if (!ComposeSemantics.isComposeNode(accessible)) return NodeSemantics.NotCompose
        val members = membersFor(accessible.javaClass) ?: return NodeSemantics.Unreadable
        return ComposeSemantics.read(members, accessible) ?: NodeSemantics.Unreadable
    }

    private fun membersFor(composeAccessibleClass: Class<*>): SemanticsMembers? {
        if (lookup == SemanticsLookup.NotTried) lookup = resolveLookup(composeAccessibleClass)
        return (lookup as? SemanticsLookup.Resolved)?.members
    }

    private fun resolveLookup(composeAccessibleClass: Class<*>): SemanticsLookup {
        val members = ComposeSemantics.resolve(composeAccessibleClass) ?: return SemanticsLookup.Unavailable
        return SemanticsLookup.Resolved(members)
    }
}

private sealed interface SemanticsLookup {
    data object NotTried : SemanticsLookup

    data class Resolved(
        val members: SemanticsMembers,
    ) : SemanticsLookup

    data object Unavailable : SemanticsLookup
}
