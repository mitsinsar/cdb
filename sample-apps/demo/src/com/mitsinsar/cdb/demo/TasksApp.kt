package com.mitsinsar.cdb.demo

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

internal const val APP_TITLE = "Tasks"
private const val WINDOW_WIDTH_DP = 480
private const val WINDOW_HEIGHT_DP = 600

fun main() =
    application {
        val windowState = rememberWindowState(width = WINDOW_WIDTH_DP.dp, height = WINDOW_HEIGHT_DP.dp)
        Window(onCloseRequest = ::exitApplication, title = APP_TITLE, state = windowState) {
            TasksScreen()
        }
    }
