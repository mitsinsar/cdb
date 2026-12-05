package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.gesture.TAP_KIND
import com.mitsinsar.cdb.mcp.tools.cdb.PointerGestureRequest
import com.mitsinsar.cdb.mcp.tools.cdb.TapRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal fun tapElement(
    request: TapRequest,
    runner: CommandRunner,
): ToolAnswer = pointerGesture(TAP_KIND, request.asPointerGesture(), runner)

private fun TapRequest.asPointerGesture(): PointerGestureRequest =
    PointerGestureRequest(app, window, text, tag, at, contains, index, role, regex, mark, waitMs, noScroll)
