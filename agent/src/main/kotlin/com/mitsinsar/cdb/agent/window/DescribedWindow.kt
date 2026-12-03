package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.protocol.window.WindowInfo

internal data class DescribedWindow(
    val handle: WindowHandle,
    val info: WindowInfo,
)
