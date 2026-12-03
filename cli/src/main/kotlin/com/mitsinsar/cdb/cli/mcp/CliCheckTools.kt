package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.mcp.tools.cdb.AccessibilityRequest
import com.mitsinsar.cdb.mcp.tools.cdb.AssertRequest
import com.mitsinsar.cdb.mcp.tools.cdb.CheckTools
import com.mitsinsar.cdb.mcp.tools.cdb.FindRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class CliCheckTools(
    private val runner: CommandRunner,
) : CheckTools {
    override fun find(request: FindRequest): ToolAnswer = findElements(request, runner)

    override fun assert(request: AssertRequest): ToolAnswer = assertElement(request, runner)

    override fun accessibility(request: AccessibilityRequest): ToolAnswer = auditAccessibility(request, runner)
}
