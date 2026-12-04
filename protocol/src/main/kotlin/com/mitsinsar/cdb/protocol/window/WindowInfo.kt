package com.mitsinsar.cdb.protocol.window

import com.mitsinsar.cdb.protocol.tree.Bounds

data class WindowInfo(
    val index: Int,
    val title: String,
    val kind: WindowKind,
    val bounds: Bounds,
    val scale: Double,
    val states: List<WindowState>,
    val ownerIndex: Int?,
    val fileDialog: FileDialogInfo? = null,
)

enum class WindowKind { FRAME, DIALOG, WINDOW, UNKNOWN }

enum class WindowState { MINIMISED, MAXIMISED, FOCUSED, RESIZABLE, MODAL, UNKNOWN }
