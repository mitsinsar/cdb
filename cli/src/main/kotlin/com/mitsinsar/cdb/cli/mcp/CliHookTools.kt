package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.mcp.tools.cdb.HookTools
import com.mitsinsar.cdb.mcp.tools.cdb.OpenRequest
import com.mitsinsar.cdb.mcp.tools.cdb.StateRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class CliHookTools(
    runner: CommandRunner,
) : HookTools {
    private val stateCall = StateCall(runner)
    private val openCall = OpenCall(runner)

    override fun state(request: StateRequest): ToolAnswer = stateCall.state(request)

    override fun open(request: OpenRequest): ToolAnswer = openCall.open(request)
}
