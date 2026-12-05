package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.CHECK_FIELD
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.STEPS_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalBoolean
import com.mitsinsar.cdb.protocol.codec.optionalInt
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.optionalStringList
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.codec.wireNameOptions
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.request.readCheck
import com.mitsinsar.cdb.protocol.request.toJsonObject
import com.mitsinsar.cdb.protocol.tree.readUiNode
import com.mitsinsar.cdb.protocol.tree.toJsonObject

private const val IS_WAIT_EXPIRED_FIELD = "isWaitExpired"
private const val REASON_FIELD = "reason"
private const val COUNT_FIELD = "count"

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
        ErrorCode.AMBIGUOUS -> readAmbiguous()
        ErrorCode.CHECK_FAILED -> AgentError.CheckFailed(readCheck(CHECK_FIELD), child("node").readUiNode())
        ErrorCode.TIMEOUT -> readTimeout()
        ErrorCode.INTERNAL -> AgentError.Internal(string("message"))
        ErrorCode.BUSY -> AgentError.Busy
        ErrorCode.HOOK_FAILED -> readHookFailed()
        else -> AgentError.Internal(code).also { reject("code", "has unknown error code \"$code\"") }
    }

private fun AgentError.details(): JsonObject =
    when (this) {
        is AgentError.UnsupportedVersion -> jsonObject("supported" to supported.toJson())
        is AgentError.NotFound -> notFoundDetails()
        is AgentError.Timeout -> timeoutDetails()
        is AgentError.CheckFailed -> checkFailedDetails()
        is AgentError.Ambiguous -> ambiguousDetails()
        is AgentError.HookFailed -> hookFailedDetails()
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
        COUNT_FIELD to count?.toJson(),
    )

private fun FieldReader.readNotFound(): AgentError.NotFound =
    AgentError.NotFound(
        closest = stringList("closest"),
        subject = subjectNamed(optionalString("subject")),
        reason = wireNameOptions<NotFoundReason>()[optionalString(REASON_FIELD)],
        steps = optionalInt(STEPS_FIELD),
        count = optionalInt(COUNT_FIELD),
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
