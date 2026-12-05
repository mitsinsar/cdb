package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.kill.AppKiller
import com.mitsinsar.cdb.cli.kill.IdentityCheck
import com.mitsinsar.cdb.cli.launch.LaunchStorage
import com.mitsinsar.cdb.cli.launch.launcherFor
import com.mitsinsar.cdb.cli.launchrecord.LaunchLookup
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.logcat.LogcatSetup
import com.mitsinsar.cdb.cli.quit.AppQuitter
import com.mitsinsar.cdb.cli.quit.QuitTools
import com.mitsinsar.cdb.cli.quit.killStopOf
import com.mitsinsar.cdb.cli.restart.RestartTools
import com.mitsinsar.cdb.cli.restart.restartContextOf
import com.mitsinsar.cdb.mcp.tools.cdb.InfoRequest
import com.mitsinsar.cdb.mcp.tools.cdb.LifecycleTools
import com.mitsinsar.cdb.mcp.tools.cdb.LogsRequest
import com.mitsinsar.cdb.mcp.tools.cdb.QuitRequest
import com.mitsinsar.cdb.mcp.tools.cdb.RestartRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import java.time.ZoneId

internal data class LifecycleSetup(
    val isAlive: (Long) -> Boolean,
    val awaitExit: (Long, Long) -> Boolean,
    val zone: ZoneId,
)

internal data class LifecycleCalls(
    val infoCall: InfoCall,
    val logsCall: LogsCall,
    val quitCall: QuitCall,
    val restartCall: RestartCall,
)

internal class CliLifecycleTools(
    private val calls: LifecycleCalls,
) : LifecycleTools {
    override fun info(request: InfoRequest): ToolAnswer = calls.infoCall.info(request)

    override fun logs(request: LogsRequest): ToolAnswer = calls.logsCall.logs(request)

    override fun quit(request: QuitRequest): ToolAnswer = calls.quitCall.quit(request)

    override fun restart(request: RestartRequest): ToolAnswer = calls.restartCall.restart(request)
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
            clock = setup.clock,
            removeStale = directory::removeStale,
            isPortFilePresent = directory::hasPortFile,
            reportWaiting = {},
            stop = killStopOf(AppKiller(directory, setup.killTools)),
        )
    val restartCall =
        RestartCall(LaunchLookup(directory, records, setup.diagnoseNoApp)) { warn ->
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
    val calls = LifecycleCalls(InfoCall(setup.runner), logsCall, QuitCall(AppQuitter(quitTools)), restartCall)
    return CliLifecycleTools(calls)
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
        diagnoseNoApp = setup.diagnoseNoApp,
    )
