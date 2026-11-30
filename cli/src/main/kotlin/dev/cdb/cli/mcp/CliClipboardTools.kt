package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.mcp.tools.cdb.ClipboardGetRequest
import dev.cdb.mcp.tools.cdb.ClipboardSetRequest
import dev.cdb.mcp.tools.cdb.ClipboardTools
import dev.cdb.mcp.tools.cdb.PasteRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal class CliClipboardTools(
    private val runner: CommandRunner,
) : ClipboardTools {
    override fun clipboardGet(request: ClipboardGetRequest): ToolAnswer = readClipboard(request, runner)

    override fun clipboardSet(request: ClipboardSetRequest): ToolAnswer = writeClipboard(request, runner)

    override fun paste(request: PasteRequest): ToolAnswer = pasteText(request, runner)
}
