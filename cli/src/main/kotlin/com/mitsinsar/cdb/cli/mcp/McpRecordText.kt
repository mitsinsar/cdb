package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.record.RecordSettings
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.RecordAction
import java.nio.file.Path

internal object McpRecordText {
    const val HELP =
        "Record a window as an animated GIF, or as PNG frames, while other tools act on the app. " +
            "Start a recording, use the other tools, then stop it to get the summary."
    val ACTION_HELP =
        "${RecordAction.START.wireName} begins recording in the background and answers after the first frame; " +
            "${RecordAction.STOP.wireName} ends it and answers the summary. One recording at a time."
    const val NOTHING_RECORDED = "Nothing is being recorded. Start with record action start."
    const val STOPPED_UNEXPECTEDLY = "The recording stopped without a result. Its error is on cdb mcp's standard error."

    fun timeoutHelp(
        defaultMs: Long,
        maxMs: Long,
    ): String =
        "Longest recording ${McpToolText.MILLISECONDS}, at most $maxMs; the recording stops by itself then. " +
            "Default: $defaultMs."

    fun startOnlyHelp(help: String): String = "$help With ${quotedStart()} only."

    fun recording(
        appLabel: String,
        path: Path,
        settings: RecordSettings,
    ): String =
        "Recording $appLabel to $path at ${settings.fps} frames a second, " +
            "for at most ${DurationText.inLargestUnit(settings.timeoutMs)}. Call record with action stop to finish."

    fun earlierStopped(summary: String): String = "An earlier recording had already stopped: $summary"

    fun alreadyRecording(path: Path): String = "Already recording to $path. Stop it first: record with action stop."

    fun unfinished(
        path: Path,
        waitMs: Long,
    ): String =
        "The recording to $path did not finish within ${DurationText.inLargestUnit(waitMs)} of the stop, " +
            "so what it wrote was removed."
}

private fun quotedStart(): String = "${ParameterName.ACTION} ${RecordAction.START.wireName}"
