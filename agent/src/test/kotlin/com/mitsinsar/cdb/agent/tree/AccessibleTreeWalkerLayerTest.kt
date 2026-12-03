package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Point
import java.util.IdentityHashMap
import java.util.concurrent.TimeUnit
import javax.accessibility.Accessible

private const val WALK_TIMEOUT_MS = 1_000L

class AccessibleTreeWalkerLayerTest {
    private val layerKinds = IdentityHashMap<Accessible, LayerKind>()

    @Test
    fun `numbers popup layers in tree order`() {
        val root = node(popup(), popup())

        val walked = walk(root)

        assertEquals(listOf(popupLayer(1), popupLayer(2)), walked.children.map { child -> child.layer })
    }

    @Test
    fun `gives every element inside a popup its layer`() {
        val root = node(popup(node(leaf())))

        val walked = walk(root)

        assertEquals(List(3) { popupLayer(1) }, layersBelow(walked))
    }

    @Test
    fun `leaves elements outside any layer without one`() {
        val root = node(node(leaf()), popup())

        val walked = walk(root)

        assertEquals(listOf(null, null), layersOf(walked.children.first()))
    }

    @Test
    fun `starts the layer numbers again for each window`() {
        val walker = walkerFor(LayerKindReader())
        walker.walk(targetOf(node(popup(), popup())))

        val secondWindow = checkNotNull(walker.walk(targetOf(node(popup()))))

        assertEquals(popupLayer(1), secondWindow.children.single().layer)
    }

    @Test
    fun `keeps the dialog kind of a dialog layer`() {
        val root = node(layerRoot(LayerKind.DIALOG))

        val walked = walk(root)

        assertEquals(NodeLayer(1, LayerKind.DIALOG), walked.children.single().layer)
    }

    @Test
    fun `starts the next layer at a popup inside another`() {
        val root = node(popup(popup()))

        val walked = walk(root)

        assertEquals(listOf(popupLayer(1), popupLayer(2)), layersBelow(walked))
    }

    @Test
    fun `numbers layers in tree order when the content root comes first`() {
        val content = node(leaf())
        val root = node(content, popup(), popup(leaf()))

        val walked = walk(root)

        assertEquals(listOf(null, popupLayer(1), popupLayer(2)), walked.children.map { child -> child.layer })
    }

    @Test
    fun `numbers layers from the last when the content root comes after them`() {
        val content = node(leaf())
        val root = node(popup(), popup(leaf()), content, leaf())

        val walked = walk(root)

        val expected = listOf(popupLayer(2), popupLayer(1), null, null)
        assertEquals(expected, walked.children.map { child -> child.layer })
    }

    private fun walk(root: Accessible): UiNode = checkNotNull(walkerFor(LayerKindReader()).walk(targetOf(root)))

    private fun walkerFor(reader: SemanticsReader): AccessibleTreeWalker {
        val deadlineNanos = TimeUnit.MILLISECONDS.toNanos(WALK_TIMEOUT_MS)
        return AccessibleTreeWalker(reader, WalkBudget.endingBefore(deadlineNanos) { 0L })
    }

    private fun targetOf(root: Accessible): WalkTarget = WalkTarget(root, windowIndex = 0, windowOrigin = Point(0, 0))

    private fun node(vararg children: Accessible): Accessible = FakeAccessible { children.toList() }

    private fun leaf(): Accessible = FakeAccessible { emptyList() }

    private fun popup(vararg children: Accessible): Accessible = layerRoot(LayerKind.POPUP, *children)

    private fun layerRoot(
        kind: LayerKind,
        vararg children: Accessible,
    ): Accessible = node(*children).also { accessible -> layerKinds[accessible] = kind }

    private fun popupLayer(index: Int): NodeLayer = NodeLayer(index, LayerKind.POPUP)

    private fun layersOf(node: UiNode): List<NodeLayer?> = listOf(node.layer) + node.children.flatMap(::layersOf)

    private fun layersBelow(root: UiNode): List<NodeLayer?> = root.children.flatMap(::layersOf)

    private inner class LayerKindReader : SemanticsReader {
        override val isSemanticsUnavailable = false

        override fun read(accessible: Accessible): NodeSemantics {
            val kind = layerKinds[accessible] ?: return NodeSemantics.NotCompose
            return NodeSemantics.Read(contentDescriptions = null, texts = null, testTag = null, layerKind = kind)
        }
    }
}
