package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.boolean
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.stringList
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.json.JsonObject

private const val KIND_STATES = "states"
private const val KIND_ROUTES = "routes"
private const val KIND_OPENED = "opened"

private const val STATES_FIELD = "states"
private const val HAS_HOOKS_FIELD = "hasHooks"
private const val ROUTES_FIELD = "routes"
private const val HANDLES_LINKS_FIELD = "handlesLinks"

internal fun HookResult.toHookJson(): JsonObject =
    when (this) {
        is CommandResult.States -> toStatesJson()
        is CommandResult.Routes -> toRoutesJson()
        CommandResult.Opened -> jsonObject(KIND_FIELD to KIND_OPENED.toJson())
    }

internal fun FieldReader.readHookResult(kind: String): HookResult? =
    when (kind) {
        KIND_STATES -> readStates()
        KIND_ROUTES -> readRoutes()
        KIND_OPENED -> CommandResult.Opened
        else -> null
    }

private fun CommandResult.States.toStatesJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_STATES.toJson(),
        STATES_FIELD to states.map { state -> state.toStateJson() }.toJsonArray(),
        HAS_HOOKS_FIELD to hasHooks.toJson(),
    )

private fun FieldReader.readStates(): CommandResult.States =
    CommandResult.States(
        states = children(STATES_FIELD).map { reader -> reader.readAppState() },
        hasHooks = boolean(HAS_HOOKS_FIELD),
    )

private fun CommandResult.Routes.toRoutesJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_ROUTES.toJson(),
        ROUTES_FIELD to routes.map { route -> route.toJson() }.toJsonArray(),
        HANDLES_LINKS_FIELD to handlesLinks.toJson(),
        HAS_HOOKS_FIELD to hasHooks.toJson(),
    )

private fun FieldReader.readRoutes(): CommandResult.Routes =
    CommandResult.Routes(
        routes = stringList(ROUTES_FIELD),
        handlesLinks = boolean(HANDLES_LINKS_FIELD),
        hasHooks = boolean(HAS_HOOKS_FIELD),
    )
