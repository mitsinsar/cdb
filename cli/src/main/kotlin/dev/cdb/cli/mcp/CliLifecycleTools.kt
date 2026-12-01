package dev.cdb.cli.mcp

import dev.cdb.cli.kill.IdentityCheck
import dev.cdb.cli.launch.LaunchStorage
import dev.cdb.cli.launch.launcherFor
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.logcat.LogcatSetup
import dev.cdb.cli.quit.AppQuitter
import dev.cdb.cli.quit.QuitTools
import dev.cdb.cli.restart.RestartTools
import dev.cdb.cli.restart.restartContextOf
import dev.cdb.mcp.tools.cdb.LifecycleTools
import dev.cdb.mcp.tools.cdb.LogsRequest
import dev.cdb.mcp.tools.cdb.QuitRequest
import dev.cdb.mcp.tools.cdb.RestartRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Files
import java.time.ZoneId

internal data class LifecycleSetup(
    val isAlive: (Long) -> Boolean,
    val awaitExit: (Long, Long) -> Boolean,
    val zone: ZoneId,
)

internal class CliLifecycleTools(
    private val logsCall: LogsCall,
    private val quitCall: QuitCall,
    private val restartCall: RestartCall,
) : LifecycleTools {
    override fun logs(request: LogsRequest): ToolAnswer = logsCall.logs(request)

    override fun quit(request: QuitRequest): ToolAnswer = quitCall.quit(request)

    override fun restart(request: RestartRequest): ToolAnswer = restartCall.restart(request)
}

internal fun cliLifecycleToolsOf(
    setup: CliToolsSetup,
    storage: LaunchStorage,
): LifecycleTools {
    val directory = setup.directory
    val records = storage.records
    val launcher = launcherFor(setup.launcher) {}
    val quitTools =
        QuitTools(
            runner = setup.runner,
            awaitExit = setup.lifecycle.awaitExit,
            removeStale = directory::removeStale,
            isPortFilePresent = { app -> Files.exists(PortFileLocation.pathFor(directory.home, app.pid)) },
            reportWaiting = {},
        )
    val restartCall =
        RestartCall(directory, records) { warn ->
            RestartTools(
                identityCheck = IdentityCheck(setup.killTools.findProcess, setup.killTools.askInfo)::check,
                stop = setup.killTools.stopper::stopVerified,
                launch = launcher::launch,
                store = records,
                contextFor = { record -> restartContextOf(setup.launcher.environment, directory.home, record) },
                warn = warn,
            )
        }
    val logsCall = LogsCall(directory, logcatSetupOf(setup, records))
    return CliLifecycleTools(logsCall, QuitCall(AppQuitter(quitTools)), restartCall)
}

private fun logcatSetupOf(
    setup: CliToolsSetup,
    records: LaunchRecordStore,
): LogcatSetup =
    LogcatSetup(
        runner = setup.runner,
        records = records,
        isAlive = setup.lifecycle.isAlive,
        awaitExit = setup.lifecycle.awaitExit,
        clock = setup.clock,
        pause = { _ -> },
        zone = setup.lifecycle.zone,
    )
