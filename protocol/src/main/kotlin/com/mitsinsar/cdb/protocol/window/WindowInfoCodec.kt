package com.mitsinsar.cdb.protocol.window

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.double
import com.mitsinsar.cdb.protocol.codec.enumChoiceOr
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.optionalInt
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.codec.wireNameOptions
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.readBounds
import com.mitsinsar.cdb.protocol.tree.toJsonObject

internal const val WINDOWS_FIELD = "windows"

private const val INDEX_FIELD = "index"
private const val TITLE_FIELD = "title"
private const val WINDOW_KIND_FIELD = "kind"
private const val BOUNDS_FIELD = "bounds"
private const val SCALE_FIELD = "scale"
private const val STATES_FIELD = "states"
private const val OWNER_FIELD = "owner"
private const val FILE_DIALOG_FIELD = "fileDialog"
private const val MODE_FIELD = "mode"
private const val DIRECTORY_FIELD = "directory"
private const val FILE_FIELD = "file"
private const val ALLOWS_SEVERAL_FIELD = "allowsSeveral"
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
        FILE_DIALOG_FIELD to fileDialog?.toJsonObject(),
    )

private fun FileDialogInfo.toJsonObject(): JsonObject =
    jsonObject(
        MODE_FIELD to mode.wireName().toJson(),
        DIRECTORY_FIELD to directory?.toJson(),
        FILE_FIELD to file?.toJson(),
        ALLOWS_SEVERAL_FIELD to allowsSeveral.toJson(),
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
            fileDialog = optionalChild(FILE_DIALOG_FIELD)?.readFileDialogInfo(),
        )
    rejectNegativeParts(info)
    return info
}

private fun FieldReader.readFileDialogInfo(): FileDialogInfo =
    FileDialogInfo(
        mode = enumChoiceOr(MODE_FIELD, FileDialogMode.UNKNOWN),
        directory = optionalString(DIRECTORY_FIELD),
        file = optionalString(FILE_FIELD),
        allowsSeveral = boolean(ALLOWS_SEVERAL_FIELD),
    )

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
