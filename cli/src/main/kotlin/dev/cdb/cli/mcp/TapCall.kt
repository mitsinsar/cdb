package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.gesture.TAP_KIND
import dev.cdb.mcp.tools.cdb.PointerGestureRequest
import dev.cdb.mcp.tools.cdb.TapRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal fun tapElement(
    request: TapRequest,
    runner: CommandRunner,
): ToolAnswer = pointerGesture(TAP_KIND, request.asPointerGesture(), runner)

private fun TapRequest.asPointerGesture(): PointerGestureRequest =
    PointerGestureRequest(app, window, text, tag, at, contains, index, role, regex, mark)
