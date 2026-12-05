package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.tree.CLOSEST_LIMIT
import com.mitsinsar.cdb.agent.tree.rankClosest
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind

private const val UNICODE_ELLIPSIS = "…"
private const val ASCII_ELLIPSIS = "..."

internal sealed interface MenuPathMatch {
    data class Item(
        val path: List<String>,
        val entry: MenuEntry,
    ) : MenuPathMatch

    data class Missing(
        val failedAt: Int,
        val closest: List<String>,
    ) : MenuPathMatch

    data class EndsOnMenu(
        val menu: MenuEntry,
    ) : MenuPathMatch

    data class Disabled(
        val entry: MenuEntry,
    ) : MenuPathMatch

    data class Unreadable(
        val menu: MenuEntry,
    ) : MenuPathMatch

    data class PastItem(
        val item: MenuEntry,
    ) : MenuPathMatch
}

internal fun matchMenuPath(
    menus: List<MenuEntry>,
    path: List<String>,
): MenuPathMatch {
    if (path.isEmpty()) return missingAt(0, menus, wanted = "")
    return matchFrom(menus, path, matched = emptyList())
}

private tailrec fun matchFrom(
    level: List<MenuEntry>,
    path: List<String>,
    matched: List<MenuEntry>,
): MenuPathMatch {
    val wanted = path.getOrNull(matched.size) ?: return finishMatch(matched)
    val parent = matched.lastOrNull()
    if (level.isEmpty() && parent != null) return matchBelow(parent)
    val entry = findEntry(level, wanted) ?: return missingAt(matched.size, level, wanted)
    return matchFrom(entry.children, path, matched + entry)
}

private fun finishMatch(matched: List<MenuEntry>): MenuPathMatch {
    val entry = matched.last()
    return when {
        entry.kind == MenuEntryKind.MENU -> MenuPathMatch.EndsOnMenu(entry)
        !entry.isEnabled -> MenuPathMatch.Disabled(entry)
        else -> MenuPathMatch.Item(matched.map { step -> step.name }, entry)
    }
}

private fun matchBelow(parent: MenuEntry): MenuPathMatch =
    when (parent.kind) {
        MenuEntryKind.MENU -> MenuPathMatch.Unreadable(parent)
        else -> MenuPathMatch.PastItem(parent)
    }

private fun missingAt(
    index: Int,
    level: List<MenuEntry>,
    wanted: String,
): MenuPathMatch.Missing =
    MenuPathMatch.Missing(index, rankClosest(level.map { entry -> entry.name }, wanted, CLOSEST_LIMIT))

private fun findEntry(
    level: List<MenuEntry>,
    wanted: String,
): MenuEntry? =
    level.firstOrNull { entry -> entry.name == wanted }
        ?: level.firstOrNull { entry -> looseName(entry.name) == looseName(wanted) }

private fun looseName(name: String): String =
    name.removeSuffix(UNICODE_ELLIPSIS).removeSuffix(ASCII_ELLIPSIS).lowercase()
