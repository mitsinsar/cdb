package dev.cdb.cli.dump

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CliText
import dev.cdb.cli.MissText
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal sealed interface DumpText {
    data class Printed(
        val text: String,
    ) : DumpText

    data class Empty(
        val warning: String,
    ) : DumpText
}

internal fun dumpWarnings(tree: CommandResult.TreeResult): List<String> =
    listOfNotNull(
        CliText.TEST_TAGS_UNAVAILABLE.takeIf { lacksTestTags(tree) },
        CliText.PARTIAL_TREE.takeUnless { tree.isComplete },
    )

internal fun compactDumpText(
    answer: AppAnswer<CommandResult.TreeResult>,
    options: CompactOptions,
): DumpText {
    if (answer.result.windows.isEmpty()) return noWindow(answer)
    val text = printCompactTree(answer.result, options)
    if (text.isEmpty()) return DumpText.Empty(CliText.noNodeMatches(options.filter.orEmpty()))
    return DumpText.Printed(text)
}

internal fun fullDumpText(answer: AppAnswer<CommandResult.TreeResult>): DumpText {
    if (answer.result.windows.isEmpty()) return noWindow(answer)
    return DumpText.Printed(printTree(answer.result))
}

internal fun dumpJson(
    tree: CommandResult.TreeResult,
    filter: String?,
): JsonObject = CommandResultCodec.encodeObject(filter?.let { text -> filterTree(tree, text) } ?: tree)

private fun lacksTestTags(tree: CommandResult.TreeResult): Boolean = !tree.hasTestTags && tree.windows.isNotEmpty()

private fun noWindow(answer: AppAnswer<CommandResult.TreeResult>): DumpText =
    DumpText.Empty(MissText.noWindowShowing(CliText.appLabel(answer.app.name, answer.app.pid)))
