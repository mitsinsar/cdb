package com.mitsinsar.cdb.mcp.tools.cdb

/**
 * The tools that read an app's process facts and logs and stop or restart it.
 *
 * Implementations must check how the arguments combine, as [CdbTools] says, and answer
 * [ToolAnswer.InvalidArguments] when they do not. [quit] and [restart] answer [ToolAnswer.Failed] when the app
 * cannot be asked, does not exit, or cannot be started again.
 */
interface LifecycleTools {
    fun info(request: InfoRequest): ToolAnswer

    fun logs(request: LogsRequest): ToolAnswer

    fun quit(request: QuitRequest): ToolAnswer

    fun restart(request: RestartRequest): ToolAnswer
}
