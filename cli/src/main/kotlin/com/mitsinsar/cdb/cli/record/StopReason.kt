package com.mitsinsar.cdb.cli.record

internal enum class StopReason(
    val wireName: String,
) {
    TIMEOUT("timeout"),
    SIGNAL("signal"),
    WINDOW_GONE("windowGone"),
    APP_GONE("appGone"),
}
