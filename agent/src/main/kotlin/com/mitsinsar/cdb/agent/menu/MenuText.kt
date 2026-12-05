package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.protocol.menu.MenuEntry

private const val NAME_SEPARATOR = ", "

internal fun disabledItemText(name: String): String = "\"$name\" is disabled"

internal fun itemNotMenuText(name: String): String = "\"$name\" is an item, not a menu"

internal fun pathEndsOnMenuText(menu: MenuEntry): String {
    if (menu.children.isEmpty()) return unreadableMenuText(menu.name)
    val itemNames = menu.children.joinToString(NAME_SEPARATOR) { child -> "\"${child.name}\"" }
    return "\"${menu.name}\" is a menu; name one of its items: $itemNames"
}

internal fun unreadableMenuText(name: String): String =
    "\"$name\" has no items cdb can read; menus the app fills only when opened can't be read"
