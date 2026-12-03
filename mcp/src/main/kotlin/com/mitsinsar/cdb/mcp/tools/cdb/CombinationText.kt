package com.mitsinsar.cdb.mcp.tools.cdb

internal object CombinationText {
    fun eitherNotBoth(
        first: String,
        second: String,
    ): String = "Give ${quoted(first)} or ${quoted(second)}, not both."

    fun onlyWithParameter(
        name: String,
        other: String,
    ): String = "${quoted(name)} goes with ${quoted(other)} only."
}
