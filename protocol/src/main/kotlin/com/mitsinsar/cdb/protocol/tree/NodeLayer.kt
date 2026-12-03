package com.mitsinsar.cdb.protocol.tree

data class NodeLayer(
    val index: Int,
    val kind: LayerKind,
)

enum class LayerKind { POPUP, DIALOG, UNKNOWN }

const val WINDOW_CONTENT_LAYER = 0

fun layerIndexOf(node: UiNode): Int = node.layer?.index ?: WINDOW_CONTENT_LAYER
