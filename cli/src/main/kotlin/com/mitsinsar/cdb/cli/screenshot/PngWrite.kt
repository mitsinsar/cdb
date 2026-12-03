package com.mitsinsar.cdb.cli.screenshot

import java.nio.file.Path

internal sealed interface PngWrite {
    data class Written(
        val path: Path,
    ) : PngWrite

    data class Failed(
        val reason: String,
    ) : PngWrite
}
