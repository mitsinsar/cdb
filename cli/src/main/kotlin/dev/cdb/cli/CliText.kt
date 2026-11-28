package dev.cdb.cli

import java.nio.file.Path

internal object CliText {
    const val CDB_HELP = "Inspect and drive Compose Desktop apps. Example: cdb --json devices"
    const val APP_OPTION_HELP = "App to act on, by name or pid. Not needed when only one app is running."
    const val JSON_OPTION_HELP = "Print the result as JSON, for scripts."
    const val DEVICES_HELP = "List running apps that have the cdb agent."
    const val DEVICES_EXAMPLE = "Example: cdb devices"
    const val CONNECTION_CLOSED = "the agent closed the connection"

    fun noAppRunning(cdbHome: Path): String =
        "No app with the cdb agent is running. Looked in ${cdbHome.resolve("apps")}. " +
            "Start the app with the cdb agent loaded, or set CDB_HOME if the agent uses another folder."

    fun cdbHomeUnreadable(
        cdbHome: Path,
        reason: String,
    ): String =
        "Could not read the apps folder in $cdbHome: $reason. Check that the folder exists and is readable by you."

    fun unresponsiveApp(
        name: String,
        pid: Long,
        reason: String,
    ): String = "Warning: $name (pid $pid) did not answer: $reason. Listing it without a window count."

    fun invalidResponse(reason: String): String = "the agent sent a response that could not be read: $reason"

    fun unexpectedResponseId(
        expected: Long,
        actual: Long,
    ): String = "the agent answered request $actual instead of request $expected"

    fun connectionFailed(reason: String): String = "could not talk to the agent: $reason"
}
