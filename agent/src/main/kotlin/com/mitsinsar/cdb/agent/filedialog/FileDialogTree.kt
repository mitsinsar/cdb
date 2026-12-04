package com.mitsinsar.cdb.agent.filedialog

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

private const val DIALOG_ROLE = "dialog"

internal fun fileDialogTree(
    index: Int,
    title: String,
): WindowTree {
    val bounds = Bounds(x = 0.0, y = 0.0, width = 0.0, height = 0.0)
    val root = UiNode(DIALOG_ROLE, title, null, emptySet(), null, bounds, null, index, emptyList())
    return WindowTree(index, title, root, isFileDialog = true)
}
