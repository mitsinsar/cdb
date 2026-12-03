package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import java.io.IOException
import java.nio.file.Path

internal fun unwritableRecording(
    path: Path,
    error: IOException,
): CommandFailure =
    CommandFailure(ExitCode.BAD_USAGE, RecordText.unwritable(path, error.message ?: error.javaClass.simpleName))
