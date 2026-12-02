package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.mcp.tools.cdb.AccessibilityRequest
import dev.cdb.mcp.tools.cdb.AssertRequest
import dev.cdb.mcp.tools.cdb.CheckTools
import dev.cdb.mcp.tools.cdb.FindRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal class CliCheckTools(
    private val runner: CommandRunner,
) : CheckTools {
    override fun find(request: FindRequest): ToolAnswer = findElements(request, runner)

    override fun assert(request: AssertRequest): ToolAnswer = assertElement(request, runner)

    override fun accessibility(request: AccessibilityRequest): ToolAnswer = auditAccessibility(request, runner)
}
