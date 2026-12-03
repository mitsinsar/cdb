package com.mitsinsar.cdb.protocol.tree

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.double
import com.mitsinsar.cdb.protocol.codec.enumChoiceOr
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.knownEnumChoices
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject

internal fun UiNode.toJsonObject(): JsonObject =
    jsonObject(
        "role" to role.toJson(),
        "name" to name?.toJson(),
        "description" to description?.toJson(),
        "states" to states.map { state -> state.wireName().toJson() }.toJsonArray(),
        "value" to value?.toJson(),
        "bounds" to bounds.toJsonObject(),
        "testTag" to testTag?.toJson(),
        "windowIndex" to windowIndex.toJson(),
        "layer" to layer?.toJsonObject(),
        "children" to children.map { node -> node.toJsonObject() }.toJsonArray(),
    )

internal fun UiNode.toFlatJsonObject(): JsonObject = copy(children = emptyList()).toJsonObject()

object UiNodeCodec {
    fun encodeFlatObject(node: UiNode): JsonObject = node.toFlatJsonObject()
}

internal fun FieldReader.readUiNode(): UiNode =
    UiNode(
        role = string("role"),
        name = optionalString("name"),
        description = optionalString("description"),
        states = knownEnumChoices<NodeState>("states"),
        value = optionalString("value"),
        bounds = child("bounds").readBounds(),
        testTag = optionalString("testTag"),
        windowIndex = int("windowIndex"),
        children = children("children").map { reader -> reader.readUiNode() },
        layer = optionalChild("layer")?.readNodeLayer(),
    )

private fun NodeLayer.toJsonObject(): JsonObject =
    jsonObject("index" to index.toJson(), KIND_FIELD to kind.wireName().toJson())

private fun FieldReader.readNodeLayer(): NodeLayer {
    val index = int("index")
    if (index < 1) reject("index", "must be 1 or more")
    return NodeLayer(index, enumChoiceOr(KIND_FIELD, LayerKind.UNKNOWN))
}

internal fun Bounds.toJsonObject(): JsonObject =
    jsonObject("x" to x.toJson(), "y" to y.toJson(), "width" to width.toJson(), "height" to height.toJson())

internal fun FieldReader.readBounds(): Bounds = Bounds(double("x"), double("y"), double("width"), double("height"))
