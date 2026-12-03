package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.rejectEmpty
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val ROUTE_FIELD = "route"
private const val PARAMETERS_FIELD = "parameters"
private const val LINK_FIELD = "link"
private const val MISSING_TARGET = "is missing; open needs a route or a link"

internal fun OpenTarget.toOpenJson(command: String): JsonObject =
    when (this) {
        is OpenTarget.Route -> toRouteJson(command)
        is OpenTarget.Link -> jsonObject(COMMAND_FIELD to command.toJson(), LINK_FIELD to link.toJson())
    }

internal fun FieldReader.readOpenTarget(): OpenTarget {
    val route = optionalString(ROUTE_FIELD)
    val link = optionalString(LINK_FIELD)
    val parameters = optional(PARAMETERS_FIELD, "an object of strings", ::asParameters)
    if (link != null) return linkTarget(link, hasRoute = route != null, hasParameters = parameters != null)
    return routeTarget(route, parameters.orEmpty())
}

private fun OpenTarget.Route.toRouteJson(command: String): JsonObject =
    jsonObject(
        COMMAND_FIELD to command.toJson(),
        ROUTE_FIELD to name.toJson(),
        PARAMETERS_FIELD to JsonObject(parameters.mapValues { (_, value) -> value.toJson() }),
    )

private fun FieldReader.linkTarget(
    link: String,
    hasRoute: Boolean,
    hasParameters: Boolean,
): OpenTarget.Link {
    if (hasRoute) reject(LINK_FIELD, "must not be given with a route")
    if (hasParameters) reject(PARAMETERS_FIELD, "must not be given with a link")
    return OpenTarget.Link(link)
}

private fun FieldReader.routeTarget(
    route: String?,
    parameters: Map<String, String>,
): OpenTarget.Route {
    val name = route ?: return OpenTarget.Route("", parameters).also { reject(ROUTE_FIELD, MISSING_TARGET) }
    rejectEmpty(ROUTE_FIELD, name)
    return OpenTarget.Route(name, parameters)
}

private fun asParameters(value: JsonValue): Map<String, String>? {
    val fields = (value as? JsonObject)?.fields ?: return null
    if (fields.values.any { field -> field !is JsonString }) return null
    return fields.mapValues { (_, field) -> (field as JsonString).value }
}
