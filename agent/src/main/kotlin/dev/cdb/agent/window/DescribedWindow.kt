package dev.cdb.agent.window

import dev.cdb.protocol.window.WindowInfo

internal data class DescribedWindow(
    val handle: WindowHandle,
    val info: WindowInfo,
)
