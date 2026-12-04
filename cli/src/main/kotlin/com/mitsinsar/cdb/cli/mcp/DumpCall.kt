package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.dump.CompactOptions
import com.mitsinsar.cdb.cli.dump.DumpText
import com.mitsinsar.cdb.cli.dump.compactDumpText
import com.mitsinsar.cdb.cli.dump.dumpJson
import com.mitsinsar.cdb.cli.dump.dumpWarnings
import com.mitsinsar.cdb.cli.dump.fileDialogHints
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.DumpRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun dumpTree(
    request: DumpRequest,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.run(request.app, Command.Dump(windowOf(request.window)))
    val options = CompactOptions(request.filter, request.maxDepth)
    return typedOutcomeOf<CommandResult.TreeResult>(outcome).toAnswer { answer -> dumpAnswer(answer, options) }
}

private fun dumpAnswer(
    answer: AppAnswer<CommandResult.TreeResult>,
    options: CompactOptions,
): ToolAnswer {
    val json = dumpJson(answer.result, options.filter)
    val warnings = dumpWarnings(answer.result)
    val hints = fileDialogHints(answer.result, MCP_FILE_DIALOG_NAMES)
    return when (val text = compactDumpText(answer, options)) {
        is DumpText.Printed -> succeeded(text.text, json, warnings + hints)
        is DumpText.Empty -> succeeded("", json, warnings + text.warning + hints)
    }
}
