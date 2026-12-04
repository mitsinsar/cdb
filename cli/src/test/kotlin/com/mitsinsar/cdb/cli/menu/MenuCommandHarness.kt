package com.mitsinsar.cdb.cli.menu

import com.mitsinsar.cdb.cli.window.CommandTestHarness
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU
import com.mitsinsar.cdb.protocol.request.COMMAND_MENU_INVOKE
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import java.nio.file.Path

internal val MAIN_WINDOW =
    WindowInfo(
        index = 0,
        title = "Main",
        kind = WindowKind.FRAME,
        bounds = Bounds(0.0, 0.0, 800.0, 600.0),
        scale = 1.0,
        states = listOf(WindowState.FOCUSED),
        ownerIndex = null,
        fileDialog = null,
    )

private fun leaf(
    name: String,
    shortcut: String? = null,
): MenuEntry = MenuEntry(name, MenuEntryKind.ITEM, shortcut, isEnabled = true, isChecked = null, children = emptyList())

internal val WORK_ITEM = leaf("Work", "meta+3")

internal val SAMPLE_MENUS =
    listOf(
        MenuEntry(
            name = "View",
            kind = MenuEntryKind.MENU,
            shortcut = null,
            isEnabled = true,
            isChecked = null,
            children =
                listOf(
                    WORK_ITEM,
                    leaf("Export…").copy(isEnabled = false),
                    leaf("Dark mode", "meta+d").copy(kind = MenuEntryKind.CHECK_ITEM, isChecked = true),
                ),
        ),
        MenuEntry("Help", MenuEntryKind.MENU, null, true, null, listOf(leaf("About"))),
    )

private val MENU_INFO =
    CommandResult.InfoResult("0.9.0", windowCount = 1, SLICE_ONE_COMMANDS + listOf(COMMAND_MENU, COMMAND_MENU_INVOKE))

internal fun menuHarness(home: Path): CommandTestHarness =
    CommandTestHarness(home) { runner -> listOf(MenuCommand(runner)) }.also { harness -> harness.info = MENU_INFO }
