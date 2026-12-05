package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.text.LINE_BREAK

private const val ERROR_LINE_INDENT = "  "

internal object NoAppDiagnosisText {
    const val NOTHING_RUNNING: String = "Start an app with cdb launch, or add the Gradle plugin."

    fun failedLaunch(launch: ExitedLaunch): String {
        val summary = "The last launch of ${launch.name} (${launch.startedTime}) exited: see its log ${launch.logFile}"
        val errorLine = launch.errorLine ?: return summary
        return "$summary$LINE_BREAK$ERROR_LINE_INDENT$errorLine"
    }

    fun withoutAgent(
        name: String,
        pid: Long,
    ): String = "${CliText.appLabel(name, pid)} is running without the agent: cdb attach $pid"

    fun stalePortFiles(removedCount: Int): String {
        if (removedCount == 1) return "Removed 1 port file of an app that is gone."
        return "Removed $removedCount port files of apps that are gone."
    }
}
