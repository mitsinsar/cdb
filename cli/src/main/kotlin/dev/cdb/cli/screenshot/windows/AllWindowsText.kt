package dev.cdb.cli.screenshot.windows

import dev.cdb.cli.screenshot.ScreenshotFlagNames
import dev.cdb.cli.text.quoted
import dev.cdb.cli.window.WINDOW_FLAG
import dev.cdb.protocol.window.WindowInfo

internal object AllWindowsText {
    private const val ALL_WINDOWS = ScreenshotFlagNames.ALL_WINDOWS
    const val OPTION_HELP =
        "Save one PNG per showing window, named from -o with the window's index before the extension."
    const val WITH_WINDOW = "$ALL_WINDOWS captures every window, so it takes no $WINDOW_FLAG."
    const val WITH_ELEMENT = "$ALL_WINDOWS captures whole windows, so it takes no element to capture."
    const val WITH_MARKS = "$ALL_WINDOWS takes no ${ScreenshotFlagNames.MARKS}; number one window at a time."
    const val WITH_COMPARE = "$ALL_WINDOWS takes no ${ScreenshotFlagNames.COMPARE}; compare one window at a time."

    fun minimised(window: WindowInfo): String = "Skipped ${windowName(window)}: it is minimised."

    fun closed(window: WindowInfo): String = "Skipped ${windowName(window)}: it closed before its picture was taken."

    fun nothingCaptured(appLabel: String): String = "No window of $appLabel could be captured."

    private fun windowName(window: WindowInfo): String = "window ${window.index} ${quoted(window.title)}"
}
