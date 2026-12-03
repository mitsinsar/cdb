package com.mitsinsar.cdb.cli.restart

internal object RestartText {
    const val HELP = "Stop an app that cdb launch started and start it again the same way."
    const val EXAMPLE = "Example: cdb restart -a MyApp"
    const val APP_HELP =
        "Running app by name or pid; if none runs, a launch by name, pid or launch id. " +
            "Not needed when only one app is running."
    const val ENV_HELP =
        "The value of a variable the app was launched with, as KEY=VALUE. Repeat it for each variable."

    fun stopTimeoutHelp(
        defaultText: String,
        format: String,
    ): String = "How long to wait for the app to quit before forcing it, $format. Default: $defaultText."

    fun restarted(
        name: String,
        previousPid: Long,
        pid: Long,
    ): String = "Restarted $name: pid $previousPid stopped, pid $pid started."

    fun startedAgain(
        name: String,
        pid: Long,
    ): String = "Started $name again (pid $pid); it was not running."

    fun withLog(
        summary: String,
        logFile: String?,
    ): String {
        if (logFile == null) return summary
        return "$summary Log: $logFile"
    }

    fun keptOldRecord(launchId: String): String =
        "Kept the record of the previous launch ($launchId), " +
            "so cdb restart can start the app again once it has stopped."

    fun didNotStop(appLabel: String): String = "$appLabel did not stop even when forced, so it was not started again."
}
