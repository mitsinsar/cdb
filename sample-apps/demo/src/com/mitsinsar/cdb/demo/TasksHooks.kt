package com.mitsinsar.cdb.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import com.mitsinsar.cdb.hooks.CdbHooks

private const val OPEN_TASKS_STATE = "openTasks"
private const val DARK_MODE_STATE = "darkMode"

@Composable
internal fun TasksHooks(
    openCount: Int,
    isDark: Boolean,
) {
    val latestOpenCount = rememberUpdatedState(openCount)
    val latestIsDark = rememberUpdatedState(isDark)
    DisposableEffect(Unit) {
        val openTasks = CdbHooks.state(OPEN_TASKS_STATE) { latestOpenCount.value }
        val darkMode = CdbHooks.state(DARK_MODE_STATE) { latestIsDark.value }
        onDispose {
            openTasks.close()
            darkMode.close()
        }
    }
}
