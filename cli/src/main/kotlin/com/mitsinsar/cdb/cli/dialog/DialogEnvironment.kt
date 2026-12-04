package com.mitsinsar.cdb.cli.dialog

import java.nio.file.Path

internal data class DialogEnvironment(
    val workingDirectory: Path,
    val osName: String,
)
