package com.mitsinsar.cdb.protocol.tree

internal fun sampleNode(
    role: String = "Button",
    name: String? = "Settings",
    children: List<UiNode> = emptyList(),
): UiNode =
    UiNode(
        role = role,
        name = name,
        description = null,
        states = setOf(NodeState.ENABLED, NodeState.SHOWING),
        value = null,
        bounds = Bounds(x = 10.0, y = 20.0, width = 100.5, height = 40.0),
        testTag = null,
        windowIndex = 0,
        children = children,
    )
