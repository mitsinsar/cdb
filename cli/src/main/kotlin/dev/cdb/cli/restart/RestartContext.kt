package dev.cdb.cli.restart

import dev.cdb.cli.launch.LaunchContext
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.launchContextOf
import dev.cdb.cli.launchrecord.LaunchRecord
import java.nio.file.Path

internal fun restartContextOf(
    environment: LaunchEnvironment,
    cdbHome: Path,
    record: LaunchRecord,
): LaunchContext = launchContextOf(environment, cdbHome).copy(workingDirectory = Path.of(record.workingDirectory))
