package dev.cdb.cli.window

internal object WindowChangeText {
    const val WINDOW_HELP = "Change one of the app's windows: move, resize, minimise, restore, focus or close it."
    const val WINDOW_EXAMPLE = "Example: cdb window resize 1280x800"
    const val WINDOW_OPTION_HELP =
        "Window to change, by title or by index. A number is an index. Not needed when the app shows one window."
    const val MOVE_HELP = "Move a window so its top-left corner is at x,y in screen points."
    const val MOVE_EXAMPLE = "Example: cdb window move 100,80 -w 0"
    const val RESIZE_HELP = "Resize a window to width x height in screen points."
    const val RESIZE_EXAMPLE = "Example: cdb window resize 1280x800"

    fun moved(
        subject: String,
        position: String,
    ): String = "Moved $subject to $position."

    fun resized(
        subject: String,
        size: String,
    ): String = "Resized $subject to $size."
}
