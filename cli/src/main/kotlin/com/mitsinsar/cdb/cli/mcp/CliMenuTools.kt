package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.mcp.tools.cdb.MenuRequest
import com.mitsinsar.cdb.mcp.tools.cdb.MenuTools
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class CliMenuTools(
    private val runner: CommandRunner,
) : MenuTools {
    override fun menu(request: MenuRequest): ToolAnswer {
        if (request.path.isEmpty()) return listMenus(request, runner)
        return chooseMenuItem(request, runner)
    }
}
