package com.mitsinsar.cdb.protocol.menu

data class MenuEntry(
    val name: String,
    val kind: MenuEntryKind,
    val shortcut: String?,
    val isEnabled: Boolean,
    val isChecked: Boolean?,
    val children: List<MenuEntry>,
)

enum class MenuEntryKind { MENU, ITEM, CHECK_ITEM, RADIO_ITEM, UNKNOWN }
