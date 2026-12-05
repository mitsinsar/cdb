package com.mitsinsar.cdb.protocol.tree

const val SCROLL_PANE_ROLE = "scroll pane"

private val WINDOW_LEVEL_ROLES = setOf("frame", "dialog", "window", "root pane", "layered pane", "glass pane")

private val ACTIONABLE_ROLES =
    setOf(
        "push button",
        "toggle button",
        "check box",
        "switch",
        "radio button",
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
