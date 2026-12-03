package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.readUiNode
import com.mitsinsar.cdb.protocol.tree.toFlatJsonObject
import com.mitsinsar.cdb.protocol.tree.toJsonObject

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
