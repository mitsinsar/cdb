package dev.cdb.mcp.tools.cdb

internal sealed interface ArgumentRead<out T> {
    data class Read<out T>(
        val value: T,
    ) : ArgumentRead<T>

    data class Invalid(
        val message: String,
    ) : ArgumentRead<Nothing>
}
