package com.mitsinsar.cdb.agent.check

import com.mitsinsar.cdb.agent.input.PARTIAL_TREE_MESSAGE
import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_MESSAGE
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.closestWindowTitles
import com.mitsinsar.cdb.agent.tree.elementNotFound
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome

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
    return Outcome.Failure(elementNotFound(closest, windowRead.windows))
}
