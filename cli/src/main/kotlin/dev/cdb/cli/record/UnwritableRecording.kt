package dev.cdb.cli.record

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import java.io.IOException
import java.nio.file.Path

internal fun unwritableRecording(
    path: Path,
    error: IOException,
): CommandFailure =
    CommandFailure(ExitCode.BAD_USAGE, RecordText.unwritable(path, error.message ?: error.javaClass.simpleName))
