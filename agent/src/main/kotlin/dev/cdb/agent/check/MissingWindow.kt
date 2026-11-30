package dev.cdb.agent.check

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
