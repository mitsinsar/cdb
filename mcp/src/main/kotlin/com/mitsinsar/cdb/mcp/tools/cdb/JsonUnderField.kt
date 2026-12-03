package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.json.jsonObject

internal fun ToolAnswer.withJsonUnder(field: String): ToolAnswer =
    when (this) {
        is ToolAnswer.Succeeded -> copy(json = jsonObject(field to json))
        is ToolAnswer.Failed, is ToolAnswer.InvalidArguments -> this
    }
