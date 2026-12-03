package com.mitsinsar.cdb.mcp.tools.cdb

/**
 * The tools that list an app's windows and change one.
 *
 * The server checks that every parameter goes with the action before calling [window]:
 * [WindowRequest.position] is set exactly when the action is [WindowAction.MOVE], [WindowRequest.size] exactly
 * when it is [WindowAction.RESIZE], and [WindowRequest.timeoutMs] only with [WindowAction.CLOSE].
 * [window] answers [ToolAnswer.Failed] when several windows match, the change does not apply to the window,
 * the window did not end up as asked, or it is still open after the timeout.
 */
interface WindowTools {
    fun windows(request: WindowsRequest): ToolAnswer

    fun window(request: WindowRequest): ToolAnswer
}
