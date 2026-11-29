package dev.cdb.cli.mcp

import dev.cdb.cli.input.KeySpecParse
import dev.cdb.mcp.tools.cdb.KeySpecResult
import dev.cdb.mcp.tools.cdb.ToolTexts
import dev.cdb.mcp.tools.cdb.ToolVocabulary
import dev.cdb.cli.input.parseKeySpec as parseCliKeySpec

internal object CliToolVocabulary : ToolVocabulary {
    override fun describe(tool: String): ToolTexts = describeTool(tool)

    override fun parseKeySpec(spec: String): KeySpecResult =
        when (val parsed = parseCliKeySpec(spec)) {
            is KeySpecParse.Parsed -> KeySpecResult.Parsed(parsed.keyPress)
            is KeySpecParse.Invalid -> KeySpecResult.Invalid(parsed.reason)
        }
}
