package dev.cdb.cli.logcat

private const val AGENT_KEPT_LINES = 2_000

internal object LogcatNoteText {
    const val CAPTURE_RESTARTED = "The agent restarted its capture: lines in between were not kept."

    fun notRunning(
        appName: String,
        launchId: String,
        logFile: String,
    ): String = "$appName is not running. Showing the log of its last launch ($launchId): $logFile"

    fun captureStarted(appName: String): String =
        "Recording $appName's output from now on: the agent keeps nothing from before the first logcat. " +
            "Apps started with cdb launch keep everything in their launch log."

    fun linesNotKept(count: Long): String =
        "… $count lines were not kept (the agent keeps the last $AGENT_KEPT_LINES). " +
            "Follow with --follow, or launch the app with cdb launch."

    fun exited(appLabel: String): String = "$appLabel exited."
}
