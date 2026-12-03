package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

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
