package com.mitsinsar.cdb.cli.inspect

internal const val NO_OPEN_FLAG = "--no-open"
internal const val INSPECT_FEATURE_NAME = "inspect"

internal object InspectText {
    const val HELP = "Open a live inspector in your browser: the app's UI tree beside a picture of its window."
    const val EXAMPLE = "Example: cdb inspect -a MyApp"
    const val WINDOW_OPTION_HELP =
        "Window to show first, by title or by index. A number is an index. The page can switch windows."
    const val NO_OPEN_OPTION_HELP = "Print the address without opening a browser."
    const val PARTIAL_TREE =
        "The tree was too large or the app too busy to read it all in time, so some elements are missing. " +
            "Refresh to try again."

    fun started(appLabel: String): String = "Inspecting $appLabel. Press Ctrl-C to stop."

    fun browserFailed(reason: String): String = "Could not open a browser ($reason). Open the address above yourself."

    fun browserExited(
        program: String,
        exitValue: Int,
    ): String = "$program exited with $exitValue"

    fun serverFailed(reason: String): String = "Could not start the inspector's web server on 127.0.0.1: $reason."
}
