package com.mitsinsar.cdb.cli.text

import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer

private const val LAYER_WORD = "layer"
private const val POPUP_WORD = "popup"
private const val DIALOG_WORD = "dialog"

internal fun layerText(layer: NodeLayer): String =
    listOfNotNull(kindWord(layer.kind), LAYER_WORD, layer.index.toString()).joinToString(" ")

internal fun bracketedLayerText(layer: NodeLayer): String = "[${layerText(layer)}]"

private fun kindWord(kind: LayerKind): String? =
    when (kind) {
        LayerKind.POPUP -> POPUP_WORD
        LayerKind.DIALOG -> DIALOG_WORD
        LayerKind.UNKNOWN -> null
    }
