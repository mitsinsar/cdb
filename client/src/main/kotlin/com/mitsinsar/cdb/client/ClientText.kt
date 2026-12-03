package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.response.CommandResult

internal object ClientText {
    fun appLabel(
        name: String,
        pid: Long,
    ): String = "$name (pid $pid)"

    fun refused(
        app: String,
        commandName: String,
        description: String,
    ): String = "$app refused $commandName: $description"

    fun unreachable(
        app: String,
        reason: String,
    ): String = "Could not reach $app: $reason"

    fun noMatchingApp(
        query: String,
        runningLabels: List<String>,
    ): String = "No running app matches \"$query\". Running: ${runningLabels.joinToString(", ")}."

    fun severalApps(runningLabels: List<String>): String =
        "Several apps are running: ${runningLabels.joinToString(", ")}. Pass a name or pid to Cdb.connect."

    fun unexpectedResult(
        app: String,
        commandName: String,
        result: CommandResult,
    ): String = "$app answered $commandName with an unexpected result: ${result.javaClass.simpleName}"
}
