package com.mitsinsar.cdb.cli.dialog

import java.nio.file.Path

internal fun absolutePathOf(
    raw: String,
    workingDirectory: Path,
): String = workingDirectory.resolve(raw).normalize().toString()
