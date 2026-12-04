package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.mcp.tools.cdb.DialogCancelRequest
import com.mitsinsar.cdb.mcp.tools.cdb.DialogChooseRequest
import com.mitsinsar.cdb.mcp.tools.cdb.DialogTools
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class CliDialogTools(
    private val runner: CommandRunner,
    private val osName: String,
) : DialogTools {
    override fun dialogChoose(request: DialogChooseRequest): ToolAnswer = chooseInDialog(request, runner, osName)

    override fun dialogCancel(request: DialogCancelRequest): ToolAnswer = cancelDialog(request, runner, osName)
}
