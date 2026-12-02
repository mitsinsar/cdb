package dev.cdb.cli.screenshot

import dev.cdb.protocol.request.WindowSelector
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
