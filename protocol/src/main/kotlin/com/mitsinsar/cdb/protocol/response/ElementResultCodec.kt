package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.readUiNode
import com.mitsinsar.cdb.protocol.tree.toJsonObject

internal const val KIND_TAPPED = "tapped"
internal const val KIND_TYPED = "typed"

internal fun CommandResult.Typed.toTypedJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_TYPED.toJson(),
        "node" to node?.toJsonObject(),
        "characterCount" to characterCount.toJson(),
        SCROLLED_STEPS_FIELD to scrolledSteps.toScrolledStepsJson(),
    )

internal fun CommandResult.Tapped.toTappedJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_TAPPED.toJson(),
        "node" to node?.toJsonObject(),
        SCROLLED_STEPS_FIELD to scrolledSteps.toScrolledStepsJson(),
    )

internal fun FieldReader.readTapped(): CommandResult.Tapped =
    CommandResult.Tapped(optionalChild("node")?.readUiNode(), readScrolledSteps())

internal fun FieldReader.readTyped(): CommandResult.Typed =
    CommandResult.Typed(optionalChild("node")?.readUiNode(), int("characterCount"), readScrolledSteps())
