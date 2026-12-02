package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalChildren
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.tree.readUiNode
import dev.cdb.protocol.tree.toJsonObject
import dev.cdb.protocol.window.WINDOWS_FIELD
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.readWindowInfo
import dev.cdb.protocol.window.toJsonObject

private const val MATCHES_FIELD = "matches"

internal fun AgentError.Ambiguous.ambiguousDetails(): JsonObject =
    jsonObject(
        MATCHES_FIELD to matches.map { node -> node.toJsonObject() }.toJsonArray(),
        WINDOWS_FIELD to windows.toJsonIfNotEmpty(),
    )

internal fun FieldReader.readAmbiguous(): AgentError.Ambiguous =
    AgentError.Ambiguous(
        matches = children(MATCHES_FIELD).map { reader -> reader.readUiNode() },
        windows = optionalChildren(WINDOWS_FIELD).map { reader -> reader.readWindowInfo() },
    )

private fun List<WindowInfo>.toJsonIfNotEmpty(): JsonValue? =
    takeIf { windows -> windows.isNotEmpty() }?.map { info -> info.toJsonObject() }?.toJsonArray()
