package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.candidateTextsOf
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.closestIn
import com.mitsinsar.cdb.agent.tree.closestWindowTitles
import com.mitsinsar.cdb.agent.tree.elementNotFound
import com.mitsinsar.cdb.agent.tree.findMatches
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal sealed interface ScrollSight {
    data class Seen(
        val observation: ScrollObservation,
        val candidateTexts: List<String>,
        val isComplete: Boolean,
    ) : ScrollSight

    data class Failed(
        val error: AgentError,
    ) : ScrollSight
}

internal fun sightOf(
    windowRead: WindowRead,
    request: Command.ScrollUntil,
): ScrollSight =
    when (windowRead) {
        is WindowRead.Windows -> {
            sightIn(windowRead, request)
        }

        is WindowRead.NoWindowMatches -> {
            val closestTitles = closestWindowTitles(windowRead.showingTitles, request.window)
            ScrollSight.Failed(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))
        }
    }

private fun sightIn(
    windowRead: WindowRead.Windows,
    request: Command.ScrollUntil,
): ScrollSight {
    if (windowRead.isFocusBeingAnnounced) return ScrollSight.Failed(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
    val windows = windowRead.windows
    val scrolled =
        scrolledNodeIn(windows, request.container)
            ?: return ScrollSight.Failed(scrolledMissing(windowRead, request.container))
    val observation = observeScroll(request.target, scrolled)
    return ScrollSight.Seen(observation, candidateTextsOf(windows, request.target), windowRead.isComplete)
}

private fun scrolledNodeIn(
    windows: List<WindowTree>,
    container: TapTarget?,
): UiNode? {
    if (container == null) return windows.firstOrNull()?.root
    val choice = chooseNode(findMatches(windows, container), indexOf(container))
    return (choice as? NodeChoice.Chosen)?.node
}

private fun scrolledMissing(
    windowRead: WindowRead.Windows,
    container: TapTarget?,
): AgentError {
    if (!windowRead.isComplete) return AgentError.Timeout(PARTIAL_TREE_MESSAGE)
    if (container == null) return AgentError.NotFound(emptyList(), MissingSubject.WINDOW)
    val closest = closestIn(windowRead.windows, container)
    return elementNotFound(closest, windowRead.windows)
}
