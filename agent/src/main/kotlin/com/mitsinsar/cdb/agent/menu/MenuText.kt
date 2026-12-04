package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.protocol.menu.MenuEntry

private const val NAME_SEPARATOR = ", "

internal fun disabledItemText(name: String): String = "\"$name\" is disabled"

internal fun pathEndsOnMenuText(menu: MenuEntry): String {
    val itemNames = menu.children.joinToString(NAME_SEPARATOR) { child -> "\"${child.name}\"" }
    return "\"${menu.name}\" is a menu; name one of its items: $itemNames"
}
