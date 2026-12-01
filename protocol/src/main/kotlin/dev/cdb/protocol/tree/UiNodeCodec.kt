package dev.cdb.protocol.tree

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.double
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.knownEnumChoices
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonObject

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
    )

internal fun Bounds.toJsonObject(): JsonObject =
    jsonObject("x" to x.toJson(), "y" to y.toJson(), "width" to width.toJson(), "height" to height.toJson())

internal fun FieldReader.readBounds(): Bounds = Bounds(double("x"), double("y"), double("width"), double("height"))
