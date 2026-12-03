package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChildren
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.tree.readUiNode
import com.mitsinsar.cdb.protocol.tree.toJsonObject
import com.mitsinsar.cdb.protocol.window.WINDOWS_FIELD
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.readWindowInfo
import com.mitsinsar.cdb.protocol.window.toJsonObject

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
