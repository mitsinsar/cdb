package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.decodeObject
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.toJsonText

private const val RESULT_FIELD = "result"
private const val ERROR_FIELD = "error"

object ResponseCodec {
    fun encode(response: Response): String = response.toJsonObject().toJsonText()

    fun decode(line: String): DecodeResult<Response> = decodeObject(line) { reader -> reader.readResponse() }

    private fun Response.toJsonObject(): JsonObject =
        when (val current = outcome) {
            is Response.Outcome.Success -> {
                jsonObject("id" to id.toJson(), RESULT_FIELD to current.result.toJsonObject())
            }

            is Response.Outcome.Failure -> {
                jsonObject("id" to id.toJson(), ERROR_FIELD to current.error.toJsonObject())
            }
        }

    private fun FieldReader.readResponse(): Response = Response(id = long("id"), outcome = readOutcome())

    private fun FieldReader.readOutcome(): Response.Outcome {
        val result = optionalChild(RESULT_FIELD)
        if (result != null) return Response.Outcome.Success(result.readCommandResult())
        val error = optionalChild(ERROR_FIELD)
        if (error != null) return Response.Outcome.Failure(error.readAgentError())
        reject(RESULT_FIELD, "is missing; a response needs a result or an error")
        return Response.Outcome.Failure(AgentError.Internal(""))
    }
}
