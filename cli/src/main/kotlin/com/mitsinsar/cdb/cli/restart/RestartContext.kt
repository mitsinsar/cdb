package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.launch.LaunchContext
import com.mitsinsar.cdb.cli.launch.LaunchEnvironment
import com.mitsinsar.cdb.cli.launch.launchContextOf
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import java.nio.file.Path

internal fun restartContextOf(
    environment: LaunchEnvironment,
    cdbHome: Path,
    record: LaunchRecord,
): LaunchContext = launchContextOf(environment, cdbHome).copy(workingDirectory = Path.of(record.workingDirectory))
