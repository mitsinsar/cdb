package dev.cdb.protocol.response

import dev.cdb.protocol.codec.CHECK_FIELD
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.STEPS_FIELD
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalBoolean
import dev.cdb.protocol.codec.optionalInt
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.optionalStringList
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.stringList
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.codec.wireNameOptions
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.request.readCheck
import dev.cdb.protocol.request.toJsonObject
import dev.cdb.protocol.tree.readUiNode
import dev.cdb.protocol.tree.toJsonObject

private const val IS_WAIT_EXPIRED_FIELD = "isWaitExpired"
private const val REASON_FIELD = "reason"

internal fun AgentError.toJsonObject(): JsonObject {
    val base = jsonObject("code" to code.toJson(), "message" to describe().toJson())
    return JsonObject(base.fields + details().fields)
}

internal fun FieldReader.readAgentError(): AgentError =
    when (val code = string("code")) {
        ErrorCode.UNAUTHORIZED -> AgentError.Unauthorized
        ErrorCode.UNSUPPORTED_VERSION -> AgentError.UnsupportedVersion(int("supported"))
        ErrorCode.BAD_REQUEST -> AgentError.BadRequest(string("message"))
        ErrorCode.NOT_FOUND -> readNotFound()
        ErrorCode.AMBIGUOUS -> AgentError.Ambiguous(children("matches").map { reader -> reader.readUiNode() })
        ErrorCode.CHECK_FAILED -> AgentError.CheckFailed(readCheck(CHECK_FIELD), child("node").readUiNode())
        ErrorCode.TIMEOUT -> readTimeout()
        ErrorCode.INTERNAL -> AgentError.Internal(string("message"))
        else -> AgentError.Internal(code).also { reject("code", "has unknown error code \"$code\"") }
    }

private fun AgentError.details(): JsonObject =
    when (this) {
        is AgentError.UnsupportedVersion -> jsonObject("supported" to supported.toJson())
        is AgentError.NotFound -> notFoundDetails()
        is AgentError.Timeout -> timeoutDetails()
        is AgentError.CheckFailed -> checkFailedDetails()
        is AgentError.Ambiguous -> jsonObject("matches" to matches.map { node -> node.toJsonObject() }.toJsonArray())
        else -> jsonObject()
    }

private fun AgentError.CheckFailed.checkFailedDetails(): JsonObject =
    jsonObject(CHECK_FIELD to check.toJsonObject(), "node" to node.toJsonObject())

private fun AgentError.NotFound.notFoundDetails(): JsonObject =
    jsonObject(
        "closest" to closest.map { text -> text.toJson() }.toJsonArray(),
        "subject" to subject.wireName().toJson(),
        REASON_FIELD to reason?.wireName()?.toJson(),
        STEPS_FIELD to steps?.toJson(),
    )

private fun FieldReader.readNotFound(): AgentError.NotFound =
    AgentError.NotFound(
        closest = stringList("closest"),
        subject = subjectNamed(optionalString("subject")),
        reason = wireNameOptions<NotFoundReason>()[optionalString(REASON_FIELD)],
        steps = optionalInt(STEPS_FIELD),
    )

private fun subjectNamed(text: String?): MissingSubject =
    wireNameOptions<MissingSubject>()[text] ?: MissingSubject.ELEMENT

private fun AgentError.Timeout.timeoutDetails(): JsonObject =
    jsonObject(
        "closest" to closest.takeIf { names -> names.isNotEmpty() }?.map { text -> text.toJson() }?.toJsonArray(),
        "busy" to busy?.toJson(),
        IS_WAIT_EXPIRED_FIELD to isWaitExpired.takeIf { isExpired -> isExpired }?.toJson(),
    )

private fun FieldReader.readTimeout(): AgentError.Timeout =
    AgentError.Timeout(
        message = string("message"),
        closest = optionalStringList("closest") ?: emptyList(),
        busy = optionalString("busy"),
        isWaitExpired = optionalBoolean(IS_WAIT_EXPIRED_FIELD) ?: false,
    )
