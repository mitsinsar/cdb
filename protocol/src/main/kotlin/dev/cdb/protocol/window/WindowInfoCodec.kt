package dev.cdb.protocol.window

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.double
import dev.cdb.protocol.codec.enumChoiceOr
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalInt
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.stringList
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.codec.wireNameOptions
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.readBounds
import dev.cdb.protocol.tree.toJsonObject

private const val INDEX_FIELD = "index"
private const val OWNER_FIELD = "owner"
private const val BOUNDS_FIELD = "bounds"

internal fun WindowInfo.toJsonObject(): JsonObject =
    jsonObject(
        INDEX_FIELD to index.toJson(),
        "title" to title.toJson(),
        "kind" to kind.wireName().toJson(),
        BOUNDS_FIELD to bounds.toJsonObject(),
        "scale" to scale.toJson(),
        "states" to states.map { state -> state.wireName().toJson() }.toJsonArray(),
        OWNER_FIELD to ownerIndex?.toJson(),
    )

internal fun FieldReader.readWindowInfo(): WindowInfo {
    val info =
        WindowInfo(
            index = int(INDEX_FIELD),
            title = string("title"),
            kind = enumChoiceOr("kind", WindowKind.UNKNOWN),
            bounds = child(BOUNDS_FIELD).readBounds(),
            scale = double("scale"),
            states = readWindowStates(),
            ownerIndex = optionalInt(OWNER_FIELD),
        )
    rejectNegativeParts(info)
    return info
}

private fun FieldReader.readWindowStates(): List<WindowState> {
    val options = wireNameOptions<WindowState>()
    return stringList("states").map { text -> options[text] ?: WindowState.UNKNOWN }
}

private fun FieldReader.rejectNegativeParts(info: WindowInfo) {
    if (info.index < 0) reject(INDEX_FIELD, "must not be negative")
    if ((info.ownerIndex ?: 0) < 0) reject(OWNER_FIELD, "must not be negative")
    rejectNegativeSize(info.bounds)
}

private fun FieldReader.rejectNegativeSize(bounds: Bounds) {
    if (bounds.width < 0) child(BOUNDS_FIELD).reject("width", "must not be negative")
    if (bounds.height < 0) child(BOUNDS_FIELD).reject("height", "must not be negative")
}
