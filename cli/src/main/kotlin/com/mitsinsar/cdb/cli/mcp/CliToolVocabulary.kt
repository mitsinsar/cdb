package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.input.KeySpecParse
import com.mitsinsar.cdb.mcp.tools.cdb.KeySpecResult
import com.mitsinsar.cdb.mcp.tools.cdb.ToolTexts
import com.mitsinsar.cdb.mcp.tools.cdb.ToolVocabulary
import com.mitsinsar.cdb.cli.input.parseKeySpec as parseCliKeySpec

internal object CliToolVocabulary : ToolVocabulary {
    override fun describe(tool: String): ToolTexts = describeTool(tool)

    override fun parseKeySpec(spec: String): KeySpecResult =
        when (val parsed = parseCliKeySpec(spec)) {
            is KeySpecParse.Parsed -> KeySpecResult.Parsed(parsed.keyPress)
            is KeySpecParse.Invalid -> KeySpecResult.Invalid(parsed.reason)
        }
}
