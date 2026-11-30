package dev.cdb.protocol.response

import dev.cdb.protocol.codec.CONTAINER_FIELD
import dev.cdb.protocol.codec.FROM_FIELD
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.STEPS_FIELD
import dev.cdb.protocol.codec.TO_FIELD
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalChild
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.readUiNode
import dev.cdb.protocol.tree.toJsonObject

private const val KIND_DOUBLE_TAPPED = "doubleTapped"
private const val KIND_RIGHT_CLICKED = "rightClicked"
private const val KIND_HOVERED = "hovered"
private const val KIND_LONG_PRESSED = "longPressed"
private const val KIND_SCROLLED = "scrolled"
private const val KIND_SCROLLED_TO = "scrolledTo"
private const val KIND_DRAGGED = "dragged"

private const val NODE_FIELD = "node"

internal fun GestureResult.toGestureJson(): JsonObject =
    when (this) {
        is CommandResult.DoubleTapped -> nodeResultJson(KIND_DOUBLE_TAPPED, node)
        is CommandResult.RightClicked -> nodeResultJson(KIND_RIGHT_CLICKED, node)
        is CommandResult.Hovered -> nodeResultJson(KIND_HOVERED, node)
        is CommandResult.LongPressed -> nodeResultJson(KIND_LONG_PRESSED, node)
        is CommandResult.Scrolled -> toScrolledJson()
        is CommandResult.ScrolledTo -> toScrolledToJson()
        is CommandResult.Dragged -> toDraggedJson()
    }

internal fun FieldReader.readGestureResult(kind: String): GestureResult? =
    when (kind) {
        KIND_DOUBLE_TAPPED -> CommandResult.DoubleTapped(readOptionalNode())
        KIND_RIGHT_CLICKED -> CommandResult.RightClicked(readOptionalNode())
        KIND_HOVERED -> CommandResult.Hovered(readOptionalNode())
        KIND_LONG_PRESSED -> CommandResult.LongPressed(readOptionalNode())
        KIND_SCROLLED -> readScrolled()
        KIND_SCROLLED_TO -> readScrolledTo()
        KIND_DRAGGED -> readDragged()
        else -> null
    }

private fun CommandResult.Scrolled.toScrolledJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_SCROLLED.toJson(),
        CONTAINER_FIELD to container?.toJsonObject(),
        STEPS_FIELD to steps.toJson(),
    )

private fun CommandResult.ScrolledTo.toScrolledToJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_SCROLLED_TO.toJson(),
        NODE_FIELD to node.toJsonObject(),
        STEPS_FIELD to steps.toJson(),
    )

private fun CommandResult.Dragged.toDraggedJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_DRAGGED.toJson(),
        FROM_FIELD to from?.toJsonObject(),
        TO_FIELD to to?.toJsonObject(),
    )

private fun FieldReader.readScrolled(): CommandResult.Scrolled =
    CommandResult.Scrolled(optionalChild(CONTAINER_FIELD)?.readUiNode(), int(STEPS_FIELD))

private fun FieldReader.readScrolledTo(): CommandResult.ScrolledTo =
    CommandResult.ScrolledTo(child(NODE_FIELD).readUiNode(), int(STEPS_FIELD))

private fun FieldReader.readDragged(): CommandResult.Dragged =
    CommandResult.Dragged(optionalChild(FROM_FIELD)?.readUiNode(), optionalChild(TO_FIELD)?.readUiNode())

private fun FieldReader.readOptionalNode(): UiNode? = optionalChild(NODE_FIELD)?.readUiNode()

private fun nodeResultJson(
    kind: String,
    node: UiNode?,
): JsonObject = jsonObject(KIND_FIELD to kind.toJson(), NODE_FIELD to node?.toJsonObject())
