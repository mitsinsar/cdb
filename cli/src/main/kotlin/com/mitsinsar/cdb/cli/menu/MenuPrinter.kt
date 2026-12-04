package com.mitsinsar.cdb.cli.menu

import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.output.jsonTextOrNull
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.cli.window.appJsonOf
import com.mitsinsar.cdb.cli.window.windowJson
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.response.CommandResult

private const val INDENT = "  "

internal object MenuPrinter {
    fun text(menus: List<MenuEntry>): String = menuLines(menus, depth = 0).joinToString("\n")

    fun listJson(
        app: PortFile,
        listed: CommandResult.MenuList,
    ): JsonObject =
        appJsonOf(app, "window" to windowJson(listed.window), "menus" to JsonArray(listed.menus.map(::entryJson)))

    fun invokedJson(
        app: PortFile,
        invoked: CommandResult.MenuInvoked,
    ): JsonObject =
        appJsonOf(
            app,
            "window" to windowJson(invoked.window),
            "path" to JsonArray(invoked.path.map(::JsonString)),
            "item" to entryJson(invoked.item),
        )
}

private fun menuLines(
    entries: List<MenuEntry>,
    depth: Int,
): List<String> {
    val rows = alignedLines(entries.map { entry -> entryRow(entry, depth) }).map(String::trimEnd)
    return entries.zip(rows).flatMap { (entry, row) -> listOf(row) + menuLines(entry.children, depth + 1) }
}

private fun entryRow(
    entry: MenuEntry,
    depth: Int,
): List<String> = listOf(INDENT.repeat(depth) + entry.name, entry.shortcut.orEmpty(), flagsOf(entry))

private fun flagsOf(entry: MenuEntry): String =
    listOfNotNull(
        MenuText.DISABLED_FLAG.takeUnless { entry.isEnabled },
        MenuText.CHECKED_FLAG.takeIf { entry.isChecked == true },
    ).joinToString(" ")

private fun entryJson(entry: MenuEntry): JsonObject =
    jsonObjectOf(
        "name" to JsonString(entry.name),
        "kind" to JsonString(entry.kind.wireName()),
        "shortcut" to jsonTextOrNull(entry.shortcut),
        "isEnabled" to JsonBoolean(entry.isEnabled),
        "isChecked" to (entry.isChecked?.let(::JsonBoolean) ?: JsonNull),
        "children" to JsonArray(entry.children.map(::entryJson)),
    )
