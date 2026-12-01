package dev.cdb.cli.launch

import dev.cdb.cli.launchrecord.LaunchRecord
import dev.cdb.cli.launchrecord.LaunchRecordStore
import java.io.IOException

internal fun recordLaunch(
    store: LaunchRecordStore,
    inputs: LaunchInputs,
    app: LaunchedApp,
): String? =
    try {
        store.write(recordOf(inputs, app))
        null
    } catch (error: IOException) {
        LaunchText.couldNotRecord(app.portFile.name, error.message ?: error.javaClass.simpleName)
    }

private fun recordOf(
    inputs: LaunchInputs,
    app: LaunchedApp,
): LaunchRecord =
    LaunchRecord(
        launchId = app.launchId,
        name = app.portFile.name,
        pid = app.portFile.pid,
        startedAt = app.portFile.startedAt,
        workingDirectory = inputs.workingDirectory.toString(),
        logFile = app.logFile?.toString(),
        launch = recordedArgumentsOf(inputs),
    )
