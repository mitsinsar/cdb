package dev.cdb.cli.screenshot

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.ScreenshotText
import dev.cdb.protocol.discovery.PortFile

internal fun invalidImage(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.invalidImage(CliText.appLabel(app.name, app.pid)))

internal fun notPng(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.notPng(CliText.appLabel(app.name, app.pid)))

internal fun missingTree(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.missingTree(CliText.appLabel(app.name, app.pid)))
