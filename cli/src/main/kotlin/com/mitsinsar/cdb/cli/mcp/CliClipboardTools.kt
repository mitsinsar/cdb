package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardGetRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardSetRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardTools
import com.mitsinsar.cdb.mcp.tools.cdb.PasteRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class CliClipboardTools(
    private val runner: CommandRunner,
) : ClipboardTools {
    override fun clipboardGet(request: ClipboardGetRequest): ToolAnswer = readClipboard(request, runner)

    override fun clipboardSet(request: ClipboardSetRequest): ToolAnswer = writeClipboard(request, runner)

    override fun paste(request: PasteRequest): ToolAnswer = pasteText(request, runner)
}
