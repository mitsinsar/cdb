package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.optionalStringLists
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.toJsonStrings
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.readUiNode
import com.mitsinsar.cdb.protocol.tree.toJsonObject

internal const val KIND_PRESSED = "pressed"

private const val MENU_ITEMS_FIELD = "menuItems"

internal fun CommandResult.Pressed.toPressedJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_PRESSED.toJson(),
        "node" to node?.toJsonObject(),
        MENU_ITEMS_FIELD to
            menuItems.takeIf { paths -> paths.isNotEmpty() }?.map { path -> path.toJsonStrings() }?.toJsonArray(),
        SCROLLED_STEPS_FIELD to scrolledSteps.toScrolledStepsJson(),
    )

internal fun FieldReader.readPressed(): CommandResult.Pressed =
    CommandResult.Pressed(
        node = optionalChild("node")?.readUiNode(),
        menuItems = optionalStringLists(MENU_ITEMS_FIELD) ?: emptyList(),
        scrolledSteps = readScrolledSteps(),
    )
