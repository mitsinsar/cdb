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

internal const val WINDOWS_FIELD = "windows"

private const val INDEX_FIELD = "index"
private const val TITLE_FIELD = "title"
private const val WINDOW_KIND_FIELD = "kind"
private const val BOUNDS_FIELD = "bounds"
private const val SCALE_FIELD = "scale"
private const val STATES_FIELD = "states"
private const val OWNER_FIELD = "owner"
private const val WIDTH_FIELD = "width"
private const val HEIGHT_FIELD = "height"

internal fun WindowInfo.toJsonObject(): JsonObject =
    jsonObject(
        INDEX_FIELD to index.toJson(),
        TITLE_FIELD to title.toJson(),
        WINDOW_KIND_FIELD to kind.wireName().toJson(),
        BOUNDS_FIELD to bounds.toJsonObject(),
        SCALE_FIELD to scale.toJson(),
        STATES_FIELD to states.map { state -> state.wireName().toJson() }.toJsonArray(),
        OWNER_FIELD to ownerIndex?.toJson(),
    )

internal fun FieldReader.readWindowInfo(): WindowInfo {
    val info =
        WindowInfo(
            index = int(INDEX_FIELD),
            title = string(TITLE_FIELD),
            kind = enumChoiceOr(WINDOW_KIND_FIELD, WindowKind.UNKNOWN),
            bounds = child(BOUNDS_FIELD).readBounds(),
            scale = double(SCALE_FIELD),
            states = readWindowStates(),
            ownerIndex = optionalInt(OWNER_FIELD),
        )
    rejectNegativeParts(info)
    return info
}

private fun FieldReader.readWindowStates(): List<WindowState> {
    val options = wireNameOptions<WindowState>()
    return stringList(STATES_FIELD).map { text -> options[text] ?: WindowState.UNKNOWN }
}

private fun FieldReader.rejectNegativeParts(info: WindowInfo) {
    if (info.index < 0) reject(INDEX_FIELD, "must not be negative")
    if ((info.ownerIndex ?: 0) < 0) reject(OWNER_FIELD, "must not be negative")
    rejectNegativeSize(info.bounds)
}

private fun FieldReader.rejectNegativeSize(bounds: Bounds) {
    if (bounds.width < 0) child(BOUNDS_FIELD).reject(WIDTH_FIELD, "must not be negative")
    if (bounds.height < 0) child(BOUNDS_FIELD).reject(HEIGHT_FIELD, "must not be negative")
}
