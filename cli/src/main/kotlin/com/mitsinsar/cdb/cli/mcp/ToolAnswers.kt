package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.failureText
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.cli.window.parseWindowSelector
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun failedWith(failure: CommandFailure): ToolAnswer = ToolAnswer.Failed(failureText(failure))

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
