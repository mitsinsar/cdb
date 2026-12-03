package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.tree.CLOSEST_LIMIT
import com.mitsinsar.cdb.agent.tree.rankClosest
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal fun hookNotFound(
    name: String,
    registeredNames: List<String>,
    subject: MissingSubject,
): Outcome = Outcome.Failure(AgentError.NotFound(rankClosest(registeredNames, name, CLOSEST_LIMIT), subject))
