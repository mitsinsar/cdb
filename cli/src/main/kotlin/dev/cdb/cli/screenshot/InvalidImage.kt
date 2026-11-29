package dev.cdb.cli.screenshot

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.ScreenshotText
import dev.cdb.protocol.discovery.PortFile

internal fun invalidImage(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.invalidImage(CliText.appLabel(app.name, app.pid)))
