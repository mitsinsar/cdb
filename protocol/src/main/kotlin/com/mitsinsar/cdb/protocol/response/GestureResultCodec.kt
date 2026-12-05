package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.CONTAINER_FIELD
import com.mitsinsar.cdb.protocol.codec.FROM_FIELD
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.STEPS_FIELD
import com.mitsinsar.cdb.protocol.codec.TO_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.readUiNode
import com.mitsinsar.cdb.protocol.tree.toJsonObject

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
        is CommandResult.DoubleTapped -> nodeResultJson(KIND_DOUBLE_TAPPED, node, scrolledSteps)
        is CommandResult.RightClicked -> nodeResultJson(KIND_RIGHT_CLICKED, node, scrolledSteps)
        is CommandResult.Hovered -> nodeResultJson(KIND_HOVERED, node, scrolledSteps)
        is CommandResult.LongPressed -> nodeResultJson(KIND_LONG_PRESSED, node, scrolledSteps)
        is CommandResult.Scrolled -> toScrolledJson()
        is CommandResult.ScrolledTo -> toScrolledToJson()
        is CommandResult.Dragged -> toDraggedJson()
    }

internal fun FieldReader.readGestureResult(kind: String): GestureResult? =
    when (kind) {
        KIND_DOUBLE_TAPPED -> CommandResult.DoubleTapped(readOptionalNode(), readScrolledSteps())
        KIND_RIGHT_CLICKED -> CommandResult.RightClicked(readOptionalNode(), readScrolledSteps())
        KIND_HOVERED -> CommandResult.Hovered(readOptionalNode(), readScrolledSteps())
        KIND_LONG_PRESSED -> CommandResult.LongPressed(readOptionalNode(), readScrolledSteps())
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
        SCROLLED_STEPS_FIELD to scrolledSteps.toScrolledStepsJson(),
    )

private fun FieldReader.readScrolled(): CommandResult.Scrolled =
    CommandResult.Scrolled(optionalChild(CONTAINER_FIELD)?.readUiNode(), int(STEPS_FIELD))

private fun FieldReader.readScrolledTo(): CommandResult.ScrolledTo =
    CommandResult.ScrolledTo(child(NODE_FIELD).readUiNode(), int(STEPS_FIELD))

private fun FieldReader.readDragged(): CommandResult.Dragged =
    CommandResult.Dragged(
        from = optionalChild(FROM_FIELD)?.readUiNode(),
        to = optionalChild(TO_FIELD)?.readUiNode(),
        scrolledSteps = readScrolledSteps(),
    )

private fun FieldReader.readOptionalNode(): UiNode? = optionalChild(NODE_FIELD)?.readUiNode()

private fun nodeResultJson(
    kind: String,
    node: UiNode?,
    scrolledSteps: Int,
): JsonObject =
    jsonObject(
        KIND_FIELD to kind.toJson(),
        NODE_FIELD to node?.toJsonObject(),
        SCROLLED_STEPS_FIELD to scrolledSteps.toScrolledStepsJson(),
    )
