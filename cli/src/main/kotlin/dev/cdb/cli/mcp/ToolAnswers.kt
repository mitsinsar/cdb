package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.window.parseWindowSelector
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult

internal const val LINE_BREAK = "\n"

internal fun failedWith(failure: CommandFailure): ToolAnswer = ToolAnswer.Failed(failure.message)

internal fun succeeded(
    text: String,
    json: JsonValue,
    warnings: List<String> = emptyList(),
): ToolAnswer = ToolAnswer.Succeeded(withWarnings(text, warnings), json)

internal fun withWarnings(
    text: String,
    warnings: List<String>,
): String = (listOf(text) + warnings).filter(String::isNotEmpty).joinToString(LINE_BREAK)

internal fun <T : CommandResult> TypedOutcome<T>.toAnswer(present: (AppAnswer<T>) -> ToolAnswer): ToolAnswer =
    when (this) {
        is TypedOutcome.Answered -> present(answer)
        is TypedOutcome.Failed -> failedWith(failure)
    }

internal fun windowOf(window: String?): WindowSelector? = window?.let(::parseWindowSelector)
