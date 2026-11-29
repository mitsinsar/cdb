package dev.cdb.cli

internal object KillText {
    const val HELP = "Stop an app: ask it to quit, then force it after a timeout."
    const val EXAMPLE = "Example: cdb kill -a MyApp --timeout 10s"
    const val ALL_HELP = "Stop every running app that has the cdb agent."
    const val FORCE_HELP = "Force the app to stop at once, without asking it to quit first."
    const val NO_FORCE_HELP = "Only ask the app to quit; leave it running if it has not quit by the timeout."
    const val FORCE_WITH_NO_FORCE = "Give at most one of --force and --no-force."
    const val FORCE_WITH_TIMEOUT = "--force stops the app at once without asking it to quit, so it takes no --timeout."
    const val ALL_WITH_APP = "--all stops every app, so it cannot be combined with -a."

    fun timeoutHelp(defaultMillis: Long): String =
        "How long to wait for the app to quit before forcing it, as 500ms, 30s or 2m. " +
            "Default: ${DurationText.of(defaultMillis)}."

    fun stopped(appLabel: String): String = "Stopped $appLabel"

    fun forcedAfter(
        appLabel: String,
        timeoutText: String,
    ): String = "Forced $appLabel to stop after $timeoutText"

    fun forced(appLabel: String): String = "Forced $appLabel to stop"

    fun stillRunning(appLabel: String): String = "$appLabel is still running"

    fun notForced(
        appLabel: String,
        pid: Long,
    ): String = "$appLabel did not quit in time. Run cdb kill -a $pid without --no-force to force it."

    fun survivedForce(appLabel: String): String =
        "$appLabel did not stop even when forced. Check that you are allowed to stop it."

    fun staleApp(
        appLabel: String,
        pid: Long,
    ): String =
        "Did not stop $appLabel: the process with pid $pid is not the app that wrote its port file, " +
            "so the port file was stale. Removed it."

    fun noProcess(
        appLabel: String,
        pid: Long,
    ): String = "Did not stop $appLabel: no process with pid $pid is running, so its port file was stale. Removed it."

    fun unverifiable(
        appLabel: String,
        pid: Long,
    ): String =
        "Did not stop $appLabel: could not confirm that pid $pid is still that app, because its start time " +
            "is unknown and its agent did not answer. Stop it yourself if you are sure it is."
}
