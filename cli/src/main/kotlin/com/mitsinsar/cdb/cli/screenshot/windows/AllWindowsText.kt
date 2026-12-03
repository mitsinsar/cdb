package com.mitsinsar.cdb.cli.screenshot.windows

import com.mitsinsar.cdb.cli.screenshot.ScreenshotModeNames
import com.mitsinsar.cdb.cli.text.numberText
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.window.WindowInfo
import java.nio.file.Path

internal object AllWindowsText {
    const val OPTION_HELP =
        "Save one PNG per showing window, named from -o with the window's index before the extension."

    fun withWindow(names: ScreenshotModeNames): String =
        "${names.allWindows} captures every window, so it takes no ${names.window}."

    fun withElement(names: ScreenshotModeNames): String =
        "${names.allWindows} captures whole windows, so it takes no element to capture."

    fun withMarks(names: ScreenshotModeNames): String =
        "${names.allWindows} takes no ${names.marks}; number one window at a time."

    fun withCompare(names: ScreenshotModeNames): String =
        "${names.allWindows} takes no ${names.compare}; compare one window at a time."

    fun captured(shot: WindowShot): String =
        "Window ${shot.window.index} ${quoted(shot.window.title)}: ${shot.result.width}x${shot.result.height} pixels " +
            "at scale ${numberText(shot.result.scale)}."

    fun minimised(window: WindowInfo): String = "Skipped ${windowName(window)}: it is minimised."

    fun closed(window: WindowInfo): String = "Skipped ${windowName(window)}: it closed before its picture was taken."

    fun nothingCaptured(appLabel: String): String = "No window of $appLabel could be captured."

    fun alreadyWritten(paths: List<Path>): String = "Already written: ${paths.joinToString(", ")}."

    private fun windowName(window: WindowInfo): String = "window ${window.index} ${quoted(window.title)}"
}
