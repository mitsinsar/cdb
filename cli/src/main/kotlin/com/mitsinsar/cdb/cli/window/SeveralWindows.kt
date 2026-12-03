package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.window.WindowInfo

internal data class SeveralWindows(
    val appLabel: String,
    val windowFlag: String,
    val windows: List<WindowInfo>,
)
