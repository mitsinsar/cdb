package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.protocol.request.WindowSelector
import java.nio.file.Path

internal data class ShotWindow(
    val app: String?,
    val window: WindowSelector?,
)

internal data class ShotRequest(
    val app: String?,
    val window: WindowSelector?,
    val output: Path,
)
