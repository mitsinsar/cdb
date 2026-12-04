package com.mitsinsar.cdb.protocol.menu

internal val sampleMenus: List<MenuEntry> =
    listOf(
        MenuEntry(
            name = "View",
            kind = MenuEntryKind.MENU,
            shortcut = null,
            isEnabled = true,
            isChecked = null,
            children =
                listOf(
                    MenuEntry(
                        "Work",
                        MenuEntryKind.ITEM,
                        "meta+3",
                        isEnabled = true,
                        isChecked = null,
                        children = emptyList(),
                    ),
                    MenuEntry(
                        "Export…",
                        MenuEntryKind.ITEM,
                        null,
                        isEnabled = false,
                        isChecked = null,
                        children = emptyList(),
                    ),
                    MenuEntry(
                        "Dark mode",
                        MenuEntryKind.CHECK_ITEM,
                        "meta+d",
                        isEnabled = true,
                        isChecked = true,
                        children = emptyList(),
                    ),
                ),
        ),
    )
