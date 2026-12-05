package com.mitsinsar.cdb.protocol.tree

const val SCROLL_PANE_ROLE = "scroll pane"
const val CHECK_BOX_ROLE = "check box"
const val SWITCH_ROLE = "switch"
const val RADIO_BUTTON_ROLE = "radio button"

private val WINDOW_LEVEL_ROLES = setOf("frame", "dialog", "window", "root pane", "layered pane", "glass pane")

private val ACTIONABLE_ROLES =
    setOf(
        "push button",
        "toggle button",
        CHECK_BOX_ROLE,
        SWITCH_ROLE,
        RADIO_BUTTON_ROLE,
        "text",
        "password text",
        "combo box",
        "slider",
        "spin box",
        "menu item",
        "page tab",
        "hyperlink",
        SCROLL_PANE_ROLE,
    )

fun isWindowLevelRole(role: String): Boolean = role.lowercase() in WINDOW_LEVEL_ROLES

fun isActionableRole(role: String): Boolean = role.lowercase() in ACTIONABLE_ROLES

fun isScrollPaneRole(role: String): Boolean = role.equals(SCROLL_PANE_ROLE, ignoreCase = true)
