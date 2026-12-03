package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.readBounds
import com.mitsinsar.cdb.protocol.tree.toJsonObject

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
