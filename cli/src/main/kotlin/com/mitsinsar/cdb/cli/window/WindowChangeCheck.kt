package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.text.positionText
import com.mitsinsar.cdb.cli.text.sizeText
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowState

private val RESTORED_AWAY = setOf(WindowState.MINIMISED, WindowState.MAXIMISED)

internal fun checkWindowChange(
    change: WindowChange,
    window: WindowInfo,
    app: PortFile,
): ChangeCheck {
    val subject = windowSubject(window, app)
    return when (change) {
        is WindowChange.Move -> checkPosition(change, window, subject)
        is WindowChange.Resize -> checkSize(change, window, subject)
        WindowChange.Minimise -> checkMinimised(window, subject)
        WindowChange.Restore -> checkRestored(window, subject)
        WindowChange.Focus -> checkFocused(window, subject, app.name)
        is WindowChange.Close -> ChangeCheck.Done
    }
}

private fun checkPosition(
    move: WindowChange.Move,
    window: WindowInfo,
    subject: String,
): ChangeCheck {
    if (window.bounds.x == move.x.toDouble() && window.bounds.y == move.y.toDouble()) return ChangeCheck.Done
    val asked = "${move.x},${move.y}"
    return ChangeCheck.NotAsAsked(WindowFailureText.elsewhere(subject, positionText(window.bounds), asked))
}

private fun checkSize(
    resize: WindowChange.Resize,
    window: WindowInfo,
    subject: String,
): ChangeCheck {
    if (window.bounds.width == resize.width.toDouble() && window.bounds.height == resize.height.toDouble()) {
        return ChangeCheck.Done
    }
    val asked = "${resize.width}x${resize.height}"
    return ChangeCheck.NotAsAsked(WindowFailureText.otherSize(subject, sizeText(window.bounds), asked))
}

private fun checkMinimised(
    window: WindowInfo,
    subject: String,
): ChangeCheck {
    if (WindowState.MINIMISED in window.states) return ChangeCheck.Done
    return ChangeCheck.NotAsAsked(WindowFailureText.notMinimised(subject))
}

private fun checkRestored(
    window: WindowInfo,
    subject: String,
): ChangeCheck {
    val kept = window.states.firstOrNull { state -> state in RESTORED_AWAY } ?: return ChangeCheck.Done
    return ChangeCheck.NotAsAsked(WindowFailureText.notRestored(subject, kept.wireName()))
}

private fun checkFocused(
    window: WindowInfo,
    subject: String,
    appName: String,
): ChangeCheck {
    if (WindowState.FOCUSED in window.states) return ChangeCheck.Done
    return ChangeCheck.NotAsAsked(WindowFailureText.notFocused(subject, appName))
}
