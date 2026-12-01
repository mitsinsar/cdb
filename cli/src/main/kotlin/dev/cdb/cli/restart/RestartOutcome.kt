package dev.cdb.cli.restart

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.launch.LaunchedApp

internal enum class PreviousStop { GRACEFUL, FORCED, NOT_RUNNING }

internal sealed interface RestartOutcome {
    data class Restarted(
        val app: LaunchedApp,
        val previousPid: Long,
        val stopped: PreviousStop,
    ) : RestartOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : RestartOutcome
}
