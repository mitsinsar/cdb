package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.window.WindowCloseTools
import com.mitsinsar.cdb.cli.window.WindowCloser
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.WindowAction
import com.mitsinsar.cdb.mcp.tools.cdb.WindowRequest
import com.mitsinsar.cdb.mcp.tools.cdb.WindowTools
import com.mitsinsar.cdb.mcp.tools.cdb.WindowsRequest

internal class CliWindowTools(
    private val runner: CommandRunner,
    private val closer: WindowCloser,
) : WindowTools {
    override fun windows(request: WindowsRequest): ToolAnswer = listWindows(request, runner)

    override fun window(request: WindowRequest): ToolAnswer {
        if (request.action == WindowAction.CLOSE) return closeWindow(request, closer)
        return changeWindow(request, runner)
    }
}

internal fun cliWindowToolsOf(setup: CliToolsSetup): WindowTools {
    val directory = setup.directory
    val closeTools =
        WindowCloseTools(
            runner = setup.runner,
            awaitExit = setup.lifecycle.awaitExit,
            isPortFilePresent = directory::hasPortFile,
            removeStale = directory::removeStale,
            reportWaiting = {},
            dialogNames = MCP_FILE_DIALOG_NAMES,
        )
    return CliWindowTools(setup.runner, WindowCloser(closeTools))
}
