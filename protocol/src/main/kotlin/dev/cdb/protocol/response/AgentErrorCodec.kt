package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.stringList
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.tree.readUiNode
import dev.cdb.protocol.tree.toJsonObject

internal fun AgentError.toJsonObject(): JsonObject {
    val base = jsonObject("code" to code.toJson(), "message" to describe().toJson())
    return JsonObject(base.fields + details().fields)
}

internal fun FieldReader.readAgentError(): AgentError =
    when (val code = string("code")) {
        ErrorCode.UNAUTHORIZED -> AgentError.Unauthorized
        ErrorCode.UNSUPPORTED_VERSION -> AgentError.UnsupportedVersion(int("supported"))
        ErrorCode.BAD_REQUEST -> AgentError.BadRequest(string("message"))
        ErrorCode.NOT_FOUND -> AgentError.NotFound(stringList("closest"))
        ErrorCode.AMBIGUOUS -> AgentError.Ambiguous(children("matches").map { reader -> reader.readUiNode() })
        ErrorCode.TIMEOUT -> AgentError.Timeout(string("message"))
        ErrorCode.INTERNAL -> AgentError.Internal(string("message"))
        else -> AgentError.Internal(code).also { reject("code", "has unknown error code \"$code\"") }
    }

private fun AgentError.details(): JsonObject =
    when (this) {
        is AgentError.UnsupportedVersion -> jsonObject("supported" to supported.toJson())
        is AgentError.NotFound -> jsonObject("closest" to closest.map { text -> text.toJson() }.toJsonArray())
        is AgentError.Ambiguous -> jsonObject("matches" to matches.map { node -> node.toJsonObject() }.toJsonArray())
        else -> jsonObject()
    }
