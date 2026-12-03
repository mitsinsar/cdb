package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject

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
