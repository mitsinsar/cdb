package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState

internal val MAIN_WINDOW =
    WindowInfo(
        index = 0,
        title = "cdb sample",
        kind = WindowKind.FRAME,
        bounds = Bounds(-20_000.0, -20_000.0, 900.0, 400.0),
        scale = 2.0,
        states = emptyList(),
        ownerIndex = null,
    )

internal val SAVE_DIALOG =
    WindowInfo(
        index = 1,
        title = "Save changes?",
        kind = WindowKind.DIALOG,
        bounds = Bounds(120.0, 80.0, 360.0, 160.0),
        scale = 2.0,
        states = listOf(WindowState.FOCUSED, WindowState.MODAL),
        ownerIndex = 0,
    )
