package com.mitsinsar.cdb.cli.environment

internal data class EnvironmentSettings(
    val locale: String?,
    val timeZone: String?,
    val scale: String?,
) {
    companion object {
        val NONE = EnvironmentSettings(locale = null, timeZone = null, scale = null)
    }
}
