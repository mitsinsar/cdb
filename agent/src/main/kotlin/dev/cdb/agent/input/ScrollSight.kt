package dev.cdb.agent.input

import dev.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import dev.cdb.agent.tree.NodeChoice
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.candidateTextsOf
import dev.cdb.agent.tree.chooseNode
import dev.cdb.agent.tree.closestTo
import dev.cdb.agent.tree.closestWindowTitles
import dev.cdb.agent.tree.findMatches
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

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
    val observation = observeScroll(windows, request.target, scrolled)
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
    val closest = closestTo(candidateTextsOf(windowRead.windows, container), container)
    return AgentError.NotFound(closest, MissingSubject.ELEMENT)
}

private fun indexOf(target: TapTarget): Int? =
    when (target) {
        is TapTarget.ByText -> target.index
        is TapTarget.ByTag -> target.index
        is TapTarget.At -> null
    }
