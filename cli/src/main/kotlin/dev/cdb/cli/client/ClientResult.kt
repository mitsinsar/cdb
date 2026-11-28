package dev.cdb.cli.client

import dev.cdb.protocol.response.Response

sealed interface ClientResult {
    data class Answered(
        val outcome: Response.Outcome,
    ) : ClientResult

    data class Unreachable(
        val reason: String,
    ) : ClientResult
}
