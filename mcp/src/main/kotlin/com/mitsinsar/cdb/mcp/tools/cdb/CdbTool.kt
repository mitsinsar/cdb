package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.ToolContent
import com.mitsinsar.cdb.mcp.tools.ToolDefinition
import com.mitsinsar.cdb.mcp.tools.ToolOutcome

internal class CdbTool<T>(
    val schema: ToolSchema,
    val read: (ToolArguments) -> ArgumentRead<T>,
    val call: (T) -> ToolAnswer,
)

internal fun <T> CdbTool<T>.toDefinition(tools: CdbTools): ToolDefinition {
    val texts = tools.describe(schema.tool)
    return ToolDefinition(schema.tool, texts.description, schema.toJson(texts)) { arguments ->
        when (val request = read(ToolArguments(arguments))) {
            is ArgumentRead.Invalid -> ToolOutcome.InvalidArguments(request.message)
            is ArgumentRead.Read -> call(request.value).toOutcome()
        }
    }
}

private fun ToolAnswer.toOutcome(): ToolOutcome =
    when (this) {
        is ToolAnswer.Failed -> ToolOutcome.Result(listOf(ToolContent.Text(message)), structured = null, isError = true)
        is ToolAnswer.Succeeded -> ToolOutcome.Result(contentOf(this), structured = json, isError = false)
        is ToolAnswer.InvalidArguments -> ToolOutcome.InvalidArguments(message)
    }

private fun contentOf(answer: ToolAnswer.Succeeded): List<ToolContent> =
    listOf(ToolContent.Text(answer.text)) + answer.images.map(ToolContent::Image)
