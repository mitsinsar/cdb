package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalChild
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.tree.readUiNode
import dev.cdb.protocol.tree.toFlatJsonObject
import dev.cdb.protocol.tree.toJsonObject

internal const val KIND_FOUND_RESULT = "found"
internal const val KIND_ASSERTED_RESULT = "asserted"

private const val NODES_FIELD = "nodes"
private const val NODE_FIELD = "node"

internal fun CommandResult.Matches.toFoundJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_FOUND_RESULT.toJson(),
        NODES_FIELD to nodes.map { node -> node.toFlatJsonObject() }.toJsonArray(),
    )

internal fun CommandResult.Asserted.toAssertedJson(): JsonObject =
    jsonObject(KIND_FIELD to KIND_ASSERTED_RESULT.toJson(), NODE_FIELD to node?.toJsonObject())

internal fun FieldReader.readMatches(): CommandResult.Matches =
    CommandResult.Matches(children(NODES_FIELD).map { reader -> reader.readUiNode() })

internal fun FieldReader.readAsserted(): CommandResult.Asserted =
    CommandResult.Asserted(optionalChild(NODE_FIELD)?.readUiNode())
