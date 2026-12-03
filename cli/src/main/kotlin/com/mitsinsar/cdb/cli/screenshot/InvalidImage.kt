package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal fun invalidImage(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.invalidImage(CliText.appLabel(app.name, app.pid)))

internal fun notPng(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.notPng(CliText.appLabel(app.name, app.pid)))

internal fun missingTree(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.missingTree(CliText.appLabel(app.name, app.pid)))
