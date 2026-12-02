package dev.cdb.client.connection

import dev.cdb.client.InternalCdbApi
import dev.cdb.protocol.response.Response

@InternalCdbApi
sealed interface ClientResult {
    data class Answered(
        val outcome: Response.Outcome,
    ) : ClientResult

    data class Refused(
        val reason: String,
    ) : ClientResult

    data class Unreachable(
        val reason: String,
    ) : ClientResult
}
