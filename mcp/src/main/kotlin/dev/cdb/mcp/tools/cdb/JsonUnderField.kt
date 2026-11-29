package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.json.jsonObject

internal fun ToolAnswer.withJsonUnder(field: String): ToolAnswer =
    when (this) {
        is ToolAnswer.Succeeded -> copy(json = jsonObject(field to json))
        is ToolAnswer.Failed, is ToolAnswer.InvalidArguments -> this
    }
