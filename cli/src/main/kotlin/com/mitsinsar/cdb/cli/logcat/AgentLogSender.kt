package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command

internal class AgentLogSender(
    private val runner: CommandRunner,
    private val app: PortFile,
) {
    private var isSupportChecked = false

    fun send(logs: Command.Logs): RunOutcome {
        val appQuery = app.pid.toString()
        if (isSupportChecked) return runner.run(appQuery, logs)
        isSupportChecked = true
        return runner.runIfSupported(appQuery, logs)
    }
}
