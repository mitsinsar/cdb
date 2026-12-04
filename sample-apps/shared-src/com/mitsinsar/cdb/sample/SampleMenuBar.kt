package com.mitsinsar.cdb.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar

private const val MENU_BAR_PROPERTY = "cdb.sample.menuBar"
private const val WORK_LINE = "cdb-sample: menu work"
private const val DARK_MODE_LINE_START = "cdb-sample: dark mode"
private const val ABOUT_LINE = "cdb-sample: menu about"

@Composable
internal fun FrameWindowScope.SampleMenuBar() {
    if (!System.getProperty(MENU_BAR_PROPERTY).toBoolean()) return
    var isDarkMode by remember { mutableStateOf(false) }
    MenuBar {
        Menu("View") {
            Item("Work", shortcut = KeyShortcut(Key.Three, meta = true), onClick = { println(WORK_LINE) })
            CheckboxItem(
                "Dark mode",
                checked = isDarkMode,
                onCheckedChange = { isChecked ->
                    isDarkMode = isChecked
                    println("$DARK_MODE_LINE_START $isChecked")
                },
            )
            Item("Export…", enabled = false, onClick = {})
        }
        Menu("Help") {
            Item("About sample", onClick = { println(ABOUT_LINE) })
        }
    }
}
