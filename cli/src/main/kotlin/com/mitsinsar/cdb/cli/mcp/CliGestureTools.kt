package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.mcp.tools.cdb.DragRequest
import com.mitsinsar.cdb.mcp.tools.cdb.GestureTools
import com.mitsinsar.cdb.mcp.tools.cdb.LongPressRequest
import com.mitsinsar.cdb.mcp.tools.cdb.PointerGestureRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ScrollRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class CliGestureTools(
    private val runner: CommandRunner,
) : GestureTools {
    override fun doubleTap(request: PointerGestureRequest): ToolAnswer = doubleTapElement(request, runner)

    override fun rightClick(request: PointerGestureRequest): ToolAnswer = rightClickElement(request, runner)

    override fun hover(request: PointerGestureRequest): ToolAnswer = hoverElement(request, runner)

    override fun longPress(request: LongPressRequest): ToolAnswer = longPressElement(request, runner)

    override fun scroll(request: ScrollRequest): ToolAnswer = scrollElement(request, runner)

    override fun drag(request: DragRequest): ToolAnswer = dragElement(request, runner)
}
