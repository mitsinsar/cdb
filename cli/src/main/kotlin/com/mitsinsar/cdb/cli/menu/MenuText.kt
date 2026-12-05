package com.mitsinsar.cdb.cli.menu

import com.mitsinsar.cdb.cli.text.quoted

private const val PATH_SEPARATOR = " > "

internal object MenuText {
    const val HELP = "List the app's menu bar, or choose an item by its menu path"
    const val EXAMPLE = "Example: cdb menu \"View\" \"Work\""
    const val PATH_HELP =
        "Menu names down to the item to choose, for example \"View\" \"Work\". Give none to list the menus."
    const val WINDOW_OPTION_HELP =
        "The window whose menu bar to use, by title or index. Default: the only window that has a menu bar."
    const val DISABLED_FLAG = "disabled"
    const val CHECKED_FLAG = "checked"

    fun pathText(path: List<String>): String = path.joinToString(PATH_SEPARATOR)

    fun chose(
        path: List<String>,
        appLabel: String,
    ): String = "Chose ${pathText(path)} in $appLabel"

    fun choseNote(path: List<String>): String = "(chose ${pathText(path)})"

    fun noMenuBar(appLabel: String): String = "No menu bar in $appLabel"

    fun noMenuEntry(
        path: List<String>,
        appLabel: String,
    ): String = "No menu entry ${quoted(pathText(path))} in $appLabel."
}
