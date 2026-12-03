package dev.cdb.agent.hooks

import dev.cdb.agent.tree.CLOSEST_LIMIT
import dev.cdb.agent.tree.rankClosest
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome

internal fun hookNotFound(
    name: String,
    registeredNames: List<String>,
    subject: MissingSubject,
): Outcome = Outcome.Failure(AgentError.NotFound(rankClosest(registeredNames, name, CLOSEST_LIMIT), subject))
