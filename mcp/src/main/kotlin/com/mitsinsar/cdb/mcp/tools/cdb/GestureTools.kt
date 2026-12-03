package com.mitsinsar.cdb.mcp.tools.cdb

/**
 * The pointer gestures the cdb tools perform.
 *
 * Implementations must check how the arguments combine, as [CdbTools] says, and answer
 * [ToolAnswer.InvalidArguments] when they do not.
 */
interface GestureTools {
    fun doubleTap(request: PointerGestureRequest): ToolAnswer

    fun rightClick(request: PointerGestureRequest): ToolAnswer

    fun hover(request: PointerGestureRequest): ToolAnswer

    fun longPress(request: LongPressRequest): ToolAnswer

    fun scroll(request: ScrollRequest): ToolAnswer

    fun drag(request: DragRequest): ToolAnswer
}
