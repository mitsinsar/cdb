package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import java.awt.image.BufferedImage
import java.util.Base64

internal const val SAMPLE_SCALE = 2.0

internal fun sampleElement(
    name: String,
    bounds: Bounds = Bounds(10.0, 10.0, 40.0, 20.0),
): UiNode =
    UiNode("push button", name, null, setOf(NodeState.ENABLED, NodeState.SHOWING), null, bounds, null, 0, emptyList())

internal fun sampleWindow(children: List<UiNode>): WindowTree {
    val root =
        UiNode("frame", "Main", null, setOf(NodeState.SHOWING), null, Bounds(0.0, 0.0, 100.0, 50.0), null, 0, children)
    return WindowTree(0, "Main", root)
}

internal fun markedScreenshotOf(window: WindowTree): CommandResult.ScreenshotResult =
    CommandResult.ScreenshotResult(
        pngBase64 =
            Base64.getEncoder().encodeToString(
                pngBytesOf(BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB)),
            ),
        width = 200,
        height = 100,
        scale = SAMPLE_SCALE,
        method = CaptureMethod.SKIKO_SNAPSHOT,
        tree = window,
    )
