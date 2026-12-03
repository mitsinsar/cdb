package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.WindowTree

internal sealed interface WindowRead {
    data class Windows(
        val windows: List<WindowTree>,
        val hasTestTags: Boolean,
        val isComplete: Boolean,
        val isFocusBeingAnnounced: Boolean,
    ) : WindowRead

    data class NoWindowMatches(
        val showingTitles: List<String>,
    ) : WindowRead
}
