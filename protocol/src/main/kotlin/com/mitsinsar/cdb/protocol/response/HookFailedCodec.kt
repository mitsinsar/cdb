package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val ROUTE_FIELD = "route"
private const val LINK_FIELD = "link"
private const val EXCEPTION_FIELD = "exception"

internal fun AgentError.HookFailed.hookFailedDetails(): JsonObject =
    jsonObject(hook.toHookField(), EXCEPTION_FIELD to exception.toJson())

internal fun FieldReader.readHookFailed(): AgentError.HookFailed =
    AgentError.HookFailed(readFailedHook(), string(EXCEPTION_FIELD))

private fun FailedHook.toHookField(): Pair<String, JsonValue> =
    when (this) {
        is FailedHook.Route -> ROUTE_FIELD to name.toJson()
        is FailedHook.Link -> LINK_FIELD to link.toJson()
    }

private fun FieldReader.readFailedHook(): FailedHook {
    val route = optionalString(ROUTE_FIELD) ?: return FailedHook.Link(string(LINK_FIELD))
    return FailedHook.Route(route)
}
