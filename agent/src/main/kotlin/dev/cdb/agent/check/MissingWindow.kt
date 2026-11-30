package dev.cdb.agent.check

import dev.cdb.agent.input.PARTIAL_TREE_MESSAGE
import dev.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.closestWindowTitles
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome

internal fun missingWindow(
    windowRead: WindowRead.NoWindowMatches,
    selector: WindowSelector?,
): Outcome {
    val closestTitles = closestWindowTitles(windowRead.showingTitles, selector)
    return Outcome.Failure(AgentError.NotFound(closestTitles, MissingSubject.WINDOW))
}

internal fun missingElement(
    windowRead: WindowRead.Windows,
    closest: List<String>,
): Outcome {
    if (windowRead.isFocusBeingAnnounced) return Outcome.Failure(AgentError.Timeout(FOCUS_ANNOUNCEMENT_MESSAGE))
    if (!windowRead.isComplete) return Outcome.Failure(AgentError.Timeout(PARTIAL_TREE_MESSAGE))
    return Outcome.Failure(AgentError.NotFound(closest, MissingSubject.ELEMENT))
}
