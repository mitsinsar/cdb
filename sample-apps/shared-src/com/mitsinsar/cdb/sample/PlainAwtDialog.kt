package com.mitsinsar.cdb.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.window.FrameWindowScope
import java.awt.Dialog
import java.awt.Frame
import java.awt.Label
import java.awt.Window

private const val AWT_DIALOG_PROPERTY = "cdb.sample.awtDialog"
private const val AWT_DIALOG_TITLE = "AWT dialog"
private const val AWT_DIALOG_TEXT = "Plain AWT dialog"
private const val AWT_DIALOG_WIDTH = 240
private const val AWT_DIALOG_HEIGHT = 120

// A window with no Compose content, for the commands that must also work on plain AWT windows.
@Composable
internal fun FrameWindowScope.PlainAwtDialog() {
    if (!System.getProperty(AWT_DIALOG_PROPERTY).toBoolean()) return
    DisposableEffect(Unit) {
        val dialog = plainDialogOwnedBy(window)
        dialog.isVisible = true
        onDispose { dialog.dispose() }
    }
}

private fun plainDialogOwnedBy(owner: Frame): Dialog =
    Dialog(owner, AWT_DIALOG_TITLE, false).apply {
        isAutoRequestFocus = false
        focusableWindowState = false
        add(Label(AWT_DIALOG_TEXT))
        setSize(AWT_DIALOG_WIDTH, AWT_DIALOG_HEIGHT)
        if (isSampleOffscreen()) moveOffscreen(this)
    }

private fun moveOffscreen(dialog: Dialog) {
    dialog.isUndecorated = true
    dialog.type = Window.Type.UTILITY
    dialog.setLocation(OFFSCREEN_POSITION, OFFSCREEN_POSITION)
}
