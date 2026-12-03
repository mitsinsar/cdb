package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.mcp.tools.cdb.HookTools
import dev.cdb.mcp.tools.cdb.OpenRequest
import dev.cdb.mcp.tools.cdb.StateRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal class CliHookTools(
    runner: CommandRunner,
) : HookTools {
    private val stateCall = StateCall(runner)
    private val openCall = OpenCall(runner)

    override fun state(request: StateRequest): ToolAnswer = stateCall.state(request)

    override fun open(request: OpenRequest): ToolAnswer = openCall.open(request)
}
