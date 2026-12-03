package com.mitsinsar.cdb.protocol.tree

internal val fullWireNode =
    UiNode(
        role = "push button",
        name = "Save",
        description = "Saves the file",
        states = linkedSetOf(NodeState.ENABLED, NodeState.FOCUSED),
        value = "draft",
        bounds = Bounds(x = 10.0, y = 20.0, width = 100.5, height = 40.0),
        testTag = "save",
        windowIndex = 0,
        children = emptyList(),
    )

internal const val FULL_NODE_JSON =
    """{"role":"push button","name":"Save","description":"Saves the file","states":["enabled","focused"],""" +
        """"value":"draft","bounds":{"x":10,"y":20,"width":100.5,"height":40},"testTag":"save","windowIndex":0,""" +
        """"children":[]}"""

internal val bareWireNode =
    UiNode(
        role = "label",
        name = null,
        description = null,
        states = emptySet(),
        value = null,
        bounds = Bounds(x = 0.0, y = 0.0, width = 0.0, height = 0.0),
        testTag = null,
        windowIndex = 1,
        children = emptyList(),
    )

internal const val BARE_NODE_JSON =
    """{"role":"label","states":[],"bounds":{"x":0,"y":0,"width":0,"height":0},"windowIndex":1,"children":[]}"""
