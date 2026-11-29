package dev.cdb.mcp.tools.cdb

internal fun ToolArguments.requiredString(name: String): String =
    string(name) ?: "".also { reject(ArgumentText.required(name)) }

internal fun ToolArguments.requiredStringList(name: String): List<String> =
    stringList(name) ?: emptyList<String>().also { reject(ArgumentText.required(name)) }
