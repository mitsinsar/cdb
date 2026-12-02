package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.window.WindowCloseTools
import dev.cdb.cli.window.WindowCloser
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.WindowAction
import dev.cdb.mcp.tools.cdb.WindowRequest
import dev.cdb.mcp.tools.cdb.WindowTools
import dev.cdb.mcp.tools.cdb.WindowsRequest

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
        )
    return CliWindowTools(setup.runner, WindowCloser(closeTools))
}
