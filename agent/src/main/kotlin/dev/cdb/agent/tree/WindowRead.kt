package dev.cdb.agent.tree

import dev.cdb.protocol.tree.WindowTree

internal sealed interface WindowRead {
    data class Windows(
        val windows: List<WindowTree>,
    ) : WindowRead

    data class NoWindowMatches(
        val showingTitles: List<String>,
    ) : WindowRead
}
