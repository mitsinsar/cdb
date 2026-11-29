package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.dump.CompactOptions
import dev.cdb.cli.dump.DumpText
import dev.cdb.cli.dump.compactDumpText
import dev.cdb.cli.dump.dumpJson
import dev.cdb.cli.dump.dumpWarnings
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.DumpRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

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
    return when (val text = compactDumpText(answer, options)) {
        is DumpText.Printed -> succeeded(text.text, json, warnings)
        is DumpText.Empty -> succeeded("", json, warnings + text.warning)
    }
}
