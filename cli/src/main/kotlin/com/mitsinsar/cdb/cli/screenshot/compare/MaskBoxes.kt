package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.pixelBoxOf
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal sealed interface MaskBoxes {
    data class Resolved(
        val boxes: List<PixelBox>,
    ) : MaskBoxes

    data class UnknownTag(
        val tag: String,
    ) : MaskBoxes
}

internal fun maskBoxesOf(
    settings: CompareSettings,
    tree: WindowTree?,
    scale: Double,
): MaskBoxes {
    val nodes = tree?.let { window -> nodesUnder(window.root) }.orEmpty()
    val taggedBounds = mutableListOf<Bounds>()
    for (tag in settings.maskTags) {
        val tagged = nodes.filter { node -> node.testTag == tag }
        if (tagged.isEmpty()) return MaskBoxes.UnknownTag(tag)
        taggedBounds += tagged.map(UiNode::bounds)
    }
    return MaskBoxes.Resolved((settings.masks + taggedBounds).map { bounds -> pixelBoxOf(bounds, scale) })
}

private fun nodesUnder(node: UiNode): List<UiNode> = listOf(node) + node.children.flatMap(::nodesUnder)
