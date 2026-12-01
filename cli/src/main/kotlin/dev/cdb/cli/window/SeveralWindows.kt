package dev.cdb.cli.window

import dev.cdb.protocol.window.WindowInfo

internal data class SeveralWindows(
    val appLabel: String,
    val windowFlag: String,
    val windows: List<WindowInfo>,
)
