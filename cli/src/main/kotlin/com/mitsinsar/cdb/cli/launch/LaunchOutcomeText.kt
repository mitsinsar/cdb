package com.mitsinsar.cdb.cli.launch

internal object LaunchOutcomeText {
    const val STOPPED = "Stopped what this launch started; --keep-on-failure leaves it running."
    const val STILL_RUNNING =
        "Tried to stop what this launch started, but some of it is still running even after being forced."
    const val KEPT_RUNNING = "Left what this launch started running, because of --keep-on-failure."
    private const val LOG_TAIL_HEADING = "Last lines of the app's output"

    fun launched(
        appLabel: String,
        logFile: String?,
    ): String {
        if (logFile == null) return "Launched $appLabel."
        return "Launched $appLabel. Log: $logFile"
    }

    fun otherLaunchedApps(appLabels: List<String>): String =
        "Other JVMs started by this launch also loaded the agent: ${appLabels.joinToString(", ")}."

    fun severalGradleApps(
        usedLabel: String,
        otherLabels: List<String>,
    ): String {
        val allLabels = listOf(usedLabel) + otherLabels
        return "${allLabels.size} apps came up for this launch: ${allLabels.joinToString(", ")}. " +
            "cdb uses $usedLabel. Give a task path, such as --task :desktopApp:run, to start one."
    }

    fun waitingFor(stage: LaunchStage): String =
        when (stage) {
            LaunchStage.PROCESS_STARTED -> "Waiting for the app to start…"
            LaunchStage.AGENT_UP -> "Waiting for the app's agent…"
            LaunchStage.UI_STARTED -> "Waiting for the app's UI to start…"
            LaunchStage.WINDOW_SHOWN -> "Waiting for the app's window…"
        }

    fun buildingWithGradle(logFile: String?): String {
        if (logFile == null) return "Building and starting the app with Gradle…"
        return "Building and starting the app with Gradle… Log: $logFile"
    }

    fun exitedEarly(exitCode: Int): String = "The app exited with code $exitCode before it was ready."

    fun exitedCleanlyWithoutApp(timeoutText: String): String =
        "The command exited with code 0 and no app came up within $timeoutText; is another copy already running?"

    fun notReadyInTime(
        timeoutText: String,
        stageReached: LaunchStage,
    ): String = "The app was not ready within $timeoutText: ${stageText(stageReached)}."

    fun logTail(
        logFile: String,
        lines: List<String>,
    ): String = "$LOG_TAIL_HEADING ($logFile):\n${lines.joinToString("\n")}"

    private fun stageText(stageReached: LaunchStage): String =
        when (stageReached) {
            LaunchStage.PROCESS_STARTED -> "the process started, but its agent never came up"
            LaunchStage.AGENT_UP -> "the agent came up, but the app's UI did not start"
            LaunchStage.UI_STARTED -> "the UI started, but no window opened"
            LaunchStage.WINDOW_SHOWN -> "a window opened"
        }
}
