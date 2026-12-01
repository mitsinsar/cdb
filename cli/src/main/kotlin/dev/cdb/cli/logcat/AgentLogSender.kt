package dev.cdb.cli.logcat

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunOutcome
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command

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
