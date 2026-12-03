package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.response.Response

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
