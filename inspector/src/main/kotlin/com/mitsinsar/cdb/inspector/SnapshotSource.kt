package com.mitsinsar.cdb.inspector

import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.window.WindowInfo

interface SnapshotSource {
    fun capture(window: WindowSelector?): Capture

    fun windows(): WindowListing
}

sealed interface Capture {
    data class Taken(
        val appLabel: String,
        val screenshot: CommandResult.ScreenshotResult,
        val notes: List<String>,
    ) : Capture

    data class NoWindow(
        val message: String,
    ) : Capture

    data class Failed(
        val message: String,
    ) : Capture
}

sealed interface WindowListing {
    data class Listed(
        val windows: List<WindowInfo>,
    ) : WindowListing

    data class Unavailable(
        val message: String,
    ) : WindowListing
}
