package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind

internal fun sampleWindow(index: Int): WindowInfo =
    WindowInfo(index, "Main", WindowKind.FRAME, Bounds(0.0, 0.0, 100.0, 100.0), 1.0, emptyList(), null)
