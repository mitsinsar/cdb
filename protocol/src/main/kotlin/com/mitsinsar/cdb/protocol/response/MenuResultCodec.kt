package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonStrings
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.menu.MENUS_FIELD
import com.mitsinsar.cdb.protocol.menu.readMenuEntries
import com.mitsinsar.cdb.protocol.menu.readMenuEntry
import com.mitsinsar.cdb.protocol.menu.toJsonArrayOfEntries
import com.mitsinsar.cdb.protocol.menu.toJsonObject
import com.mitsinsar.cdb.protocol.request.MENU_PATH_FIELD
import com.mitsinsar.cdb.protocol.request.WINDOW_FIELD
import com.mitsinsar.cdb.protocol.window.readWindowInfo
import com.mitsinsar.cdb.protocol.window.toJsonObject

private const val KIND_MENU_LIST = "menuList"
private const val KIND_MENU_INVOKED = "menuInvoked"

private const val ITEM_FIELD = "item"

internal fun MenuResult.toMenuJson(): JsonObject =
    when (this) {
        is CommandResult.MenuList -> toListJson()
        is CommandResult.MenuInvoked -> toInvokedJson()
    }

internal fun FieldReader.readMenuResult(kind: String): MenuResult? =
    when (kind) {
        KIND_MENU_LIST -> CommandResult.MenuList(child(WINDOW_FIELD).readWindowInfo(), readMenuEntries(MENUS_FIELD))
        KIND_MENU_INVOKED -> readInvoked()
        else -> null
    }

private fun CommandResult.MenuList.toListJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_MENU_LIST.toJson(),
        WINDOW_FIELD to window.toJsonObject(),
        MENUS_FIELD to menus.toJsonArrayOfEntries(),
    )

private fun CommandResult.MenuInvoked.toInvokedJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_MENU_INVOKED.toJson(),
        WINDOW_FIELD to window.toJsonObject(),
        MENU_PATH_FIELD to path.toJsonStrings(),
        ITEM_FIELD to item.toJsonObject(),
    )

private fun FieldReader.readInvoked(): CommandResult.MenuInvoked =
    CommandResult.MenuInvoked(
        window = child(WINDOW_FIELD).readWindowInfo(),
        path = stringList(MENU_PATH_FIELD),
        item = child(ITEM_FIELD).readMenuEntry(),
    )
