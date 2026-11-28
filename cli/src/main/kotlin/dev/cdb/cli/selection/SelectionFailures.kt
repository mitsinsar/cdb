package dev.cdb.cli.selection

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import java.nio.file.Path

internal fun noAppRunning(cdbHome: Path): CommandFailure =
    CommandFailure(ExitCode.NO_APP, CliText.noAppRunning(cdbHome))
