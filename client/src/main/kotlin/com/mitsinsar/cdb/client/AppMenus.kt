@file:JvmName("CdbAppMenus")

package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult

/**
 * Lists the menu bar of [window] as a tree of menus and items. Default: the only window that has a menu bar.
 * @throws CdbException.Refused with `NotFound` when the app has no menu bar or no window matches, or `Ambiguous`
 *   when [window] is null and several windows have a menu bar.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.menus(window: WindowSelector? = null): List<MenuEntry> =
    sendExpecting<CommandResult.MenuList>(Command.ListMenu(window)).menus

/**
 * Chooses the menu item at the path that starts with the menu [topMenu] and goes on with [pathBelow], such as
 * `menu("View", "Work")`, and returns that item. The menu is not opened, and the app's menu listeners do not run.
 * @throws CdbException.Refused with `NotFound` when no menu or item has a name in the path (its `closest` names the
 *   nearest ones), or `BadRequest` when the item is disabled, the path ends on a menu, or it goes on past an item or
 *   a menu cdb cannot read.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.menu(
    topMenu: String,
    vararg pathBelow: String,
): MenuEntry =
    sendExpecting<CommandResult.MenuInvoked>(Command.InvokeMenu(window = null, path = listOf(topMenu) + pathBelow)).item
