package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MenuPathMatchTest {
    private val work = item("Work")
    private val settings = item("Settings…")
    private val view = menu("View", work, settings, item("Off", isEnabled = false))
    private val menus = listOf(menu("File"), view)

    @Test
    fun `matches an item by exact names`() {
        val match = matchMenuPath(menus, listOf("View", "Work"))

        assertEquals(MenuPathMatch.Item(listOf("View", "Work"), work), match)
    }

    @Test
    fun `matches a name ignoring case`() {
        val match = matchMenuPath(menus, listOf("view", "WORK"))

        assertEquals(MenuPathMatch.Item(listOf("View", "Work"), work), match)
    }

    @Test
    fun `matches an item whose name ends with an ellipsis`() {
        val match = matchMenuPath(menus, listOf("View", "Settings"))

        assertEquals(MenuPathMatch.Item(listOf("View", "Settings…"), settings), match)
    }

    @Test
    fun `reports the closest names at the level that failed`() {
        val match = matchMenuPath(menus, listOf("View", "Wrok"))

        assertEquals(MenuPathMatch.Missing(1, listOf("Work", "Off", "Settings…")), match)
    }

    @Test
    fun `reports a path that ends on a menu`() {
        val match = matchMenuPath(menus, listOf("View"))

        assertEquals(MenuPathMatch.EndsOnMenu(view), match)
    }

    @Test
    fun `reports a disabled item`() {
        val match = matchMenuPath(menus, listOf("View", "Off"))

        assertEquals(MenuPathMatch.Disabled(view.children[2]), match)
    }

    @Test
    fun `reports an unreadable menu when a name follows a menu without items`() {
        val match = matchMenuPath(menus, listOf("File", "New"))

        assertEquals(MenuPathMatch.Unreadable(menus[0]), match)
    }

    @Test
    fun `reports an item when a name follows it`() {
        val match = matchMenuPath(menus, listOf("View", "Work", "Now"))

        assertEquals(MenuPathMatch.PastItem(work), match)
    }

    @Test
    fun `picks the first of two items with the same name`() {
        val first = item("Same")
        val twins = listOf(menu("Menu", first, item("Same", isEnabled = false)))

        val match = matchMenuPath(twins, listOf("Menu", "Same"))

        assertEquals(MenuPathMatch.Item(listOf("Menu", "Same"), first), match)
    }

    private fun item(
        name: String,
        isEnabled: Boolean = true,
    ) = MenuEntry(name, MenuEntryKind.ITEM, null, isEnabled, null, emptyList())

    private fun menu(
        name: String,
        vararg children: MenuEntry,
    ) = MenuEntry(name, MenuEntryKind.MENU, null, true, null, children.toList())
}
