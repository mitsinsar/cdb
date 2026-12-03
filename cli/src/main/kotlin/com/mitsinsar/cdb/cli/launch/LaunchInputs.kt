package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

internal data class LaunchInputs(
    val requested: RequestedLaunch,
    val workingDirectory: Path,
    val until: Until,
    val log: Path?,
)
