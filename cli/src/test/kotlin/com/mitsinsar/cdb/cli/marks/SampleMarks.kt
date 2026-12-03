package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun sampleMarkSet(name: String? = "Save"): MarkSet =
    MarkSet(
        window = 0,
        marks =
            listOf(
                Mark(1, MarkedElement("push button", name, "save", 0, Bounds(0.0, 295.0, 101.0, 36.0))),
                Mark(2, MarkedElement("text", null, null, 0, Bounds(0.0, 65.0, 280.5, 56.0))),
            ),
    )

internal fun markWindow(vararg children: UiNode): WindowTree =
    WindowTree(
        0,
        "Main",
        markNode("frame", name = "Main", bounds = Bounds(0.0, 0.0, 400.0, 300.0)).copy(children = children.toList()),
    )

internal fun markButton(
    name: String,
    bounds: Bounds = Bounds(0.0, 0.0, 80.0, 30.0),
    children: List<UiNode> = emptyList(),
): UiNode = markNode("push button", name = name, bounds = bounds).copy(children = children)

internal fun markNode(
    role: String,
    name: String? = null,
    bounds: Bounds = Bounds(0.0, 0.0, 80.0, 30.0),
): UiNode =
    UiNode(
        role = role,
        name = name,
        description = null,
        states = setOf(NodeState.ENABLED, NodeState.SHOWING),
        value = null,
        bounds = bounds,
        testTag = null,
        windowIndex = 0,
        children = emptyList(),
    )

internal fun inLayer(
    node: UiNode,
    layer: NodeLayer,
): UiNode = node.copy(layer = layer)
