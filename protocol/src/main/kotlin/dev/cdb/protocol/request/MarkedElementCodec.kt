package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.tree.readBounds
import dev.cdb.protocol.tree.toJsonObject

private const val ROLE_FIELD = "role"
private const val NAME_FIELD = "name"
private const val TEST_TAG_FIELD = "testTag"
private const val WINDOW_INDEX_FIELD = "windowIndex"
private const val BOUNDS_FIELD = "bounds"

internal fun MarkedElement.toJsonObject(): JsonObject =
    jsonObject(
        ROLE_FIELD to role.toJson(),
        NAME_FIELD to name?.toJson(),
        TEST_TAG_FIELD to testTag?.toJson(),
        WINDOW_INDEX_FIELD to windowIndex.toJson(),
        BOUNDS_FIELD to bounds.toJsonObject(),
    )

internal fun FieldReader.readMarkedElement(): MarkedElement {
    val element =
        MarkedElement(
            role = string(ROLE_FIELD),
            name = optionalString(NAME_FIELD),
            testTag = optionalString(TEST_TAG_FIELD),
            windowIndex = int(WINDOW_INDEX_FIELD),
            bounds = child(BOUNDS_FIELD).readBounds(),
        )
    if (element.role.isBlank()) reject(ROLE_FIELD, "must not be blank")
    return element
}
