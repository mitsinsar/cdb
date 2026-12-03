package com.mitsinsar.cdb.agent.window

import java.awt.Desktop

// On macOS, toFront and requestFocus do not activate an app that is not active, so its window cannot take keyboard
// focus. The app has to ask to come forward first; elsewhere this action is unsupported and focus works without it.
internal fun requestAppForeground() {
    if (!Desktop.isDesktopSupported()) return
    val desktop = Desktop.getDesktop()
    if (!desktop.isSupported(Desktop.Action.APP_REQUEST_FOREGROUND)) return
    desktop.requestForeground(false)
}
