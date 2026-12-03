package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.text.quoted

internal object WindowText {
    const val WINDOWS_HELP = "List the app's windows and dialogs, with their position, size, scale and state."
    const val WINDOWS_EXAMPLE = "Example: cdb windows -a MyApp"

    fun noShowingWindow(appLabel: String): String = "$appLabel has no showing window."

    fun severalWindows(several: SeveralWindows): String =
        listed("${several.appLabel} has ${several.windows.size} windows; name one with ${several.windowFlag}:", several)

    fun severalTitled(
        several: SeveralWindows,
        title: String,
    ): String =
        listed(
            "${several.windows.size} windows of ${several.appLabel} are titled ${quoted(title)}; " +
                "name one by index with ${several.windowFlag}:",
            several,
        )

    private fun listed(
        header: String,
        several: SeveralWindows,
    ): String = (listOf(header) + windowChoiceLines(several.windows).map { line -> "  $line" }).joinToString("\n")
}
