package com.mitsinsar.cdb.protocol.tree

data class WindowTree(
    val index: Int,
    val title: String,
    val root: UiNode,
    val isFileDialog: Boolean = false,
)
