package com.mitsinsar.cdb.cli.window

internal object WindowChangeText {
    const val WINDOW_HELP = "Change one of the app's windows: move, resize, minimise, restore, focus or close it."
    const val WINDOW_EXAMPLE = "Example: cdb window resize 1280x800"
    const val WINDOW_OPTION_HELP =
        "Window to change, by title or by index. A number is an index. Not needed when the app shows one window. " +
            "Can also be given as the first argument."
    const val MOVE_HELP = "Move a window so its top-left corner is at x,y in screen points."
    const val MOVE_EXAMPLE = "Example: cdb window move 0 100,80"
    const val RESIZE_HELP = "Resize a window to width x height in screen points."
    const val RESIZE_EXAMPLE = "Example: cdb window resize 1 1280 800"
    const val MINIMISE_HELP = "Minimise a window to the Dock or taskbar."
    const val MINIMISE_EXAMPLE = "Example: cdb window minimise Settings"
    const val RESTORE_HELP = "Restore a minimised or maximised window to its normal size."
    const val RESTORE_EXAMPLE = "Example: cdb window restore Settings"
    const val FOCUS_HELP =
        "Bring a window to the front and give it keyboard focus. This is the only cdb command that takes focus " +
            "from other apps."
    const val FOCUS_EXAMPLE = "Example: cdb window focus Settings"

    fun moved(
        subject: String,
        position: String,
    ): String = "Moved $subject to $position."

    fun resized(
        subject: String,
        size: String,
    ): String = "Resized $subject to $size."

    fun minimised(subject: String): String = "Minimised $subject."

    fun restored(subject: String): String = "Restored $subject."

    fun focused(subject: String): String = "Focused $subject."
}
