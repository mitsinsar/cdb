package com.mitsinsar.cdb.protocol.menu

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.enumChoiceOr
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalBoolean
import com.mitsinsar.cdb.protocol.codec.optionalChildren
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val NAME_FIELD = "name"
private const val KIND_ENTRY_FIELD = "kind"
private const val SHORTCUT_FIELD = "shortcut"
private const val IS_ENABLED_FIELD = "isEnabled"
private const val IS_CHECKED_FIELD = "isChecked"
private const val CHILDREN_FIELD = "children"

internal const val MENUS_FIELD = "menus"

internal fun MenuEntry.toJsonObject(): JsonObject =
    jsonObject(
        NAME_FIELD to name.toJson(),
        KIND_ENTRY_FIELD to kind.wireName().toJson(),
        SHORTCUT_FIELD to shortcut?.toJson(),
        IS_ENABLED_FIELD to isEnabled.toJson(),
        IS_CHECKED_FIELD to isChecked?.toJson(),
        CHILDREN_FIELD to children.takeIf { entries -> entries.isNotEmpty() }?.toJsonArrayOfEntries(),
    )

internal fun List<MenuEntry>.toJsonArrayOfEntries() = map { entry -> entry.toJsonObject() }.toJsonArray()

internal fun FieldReader.readMenuEntry(): MenuEntry =
    MenuEntry(
        name = string(NAME_FIELD),
        kind = enumChoiceOr(KIND_ENTRY_FIELD, MenuEntryKind.UNKNOWN),
        shortcut = optionalString(SHORTCUT_FIELD),
        isEnabled = boolean(IS_ENABLED_FIELD),
        isChecked = optionalBoolean(IS_CHECKED_FIELD),
        children = optionalChildren(CHILDREN_FIELD).map { reader -> reader.readMenuEntry() },
    )

internal fun FieldReader.readMenuEntries(name: String): List<MenuEntry> =
    children(name).map { reader -> reader.readMenuEntry() }
