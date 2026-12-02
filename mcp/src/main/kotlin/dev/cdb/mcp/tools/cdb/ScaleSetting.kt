package dev.cdb.mcp.tools.cdb

sealed interface ScaleSetting {
    data class Value(
        val scale: Double,
    ) : ScaleSetting

    data class Text(
        val text: String,
    ) : ScaleSetting
}
