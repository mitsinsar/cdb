package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.failureText
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.record.RECORD_DEFAULT_FPS
import com.mitsinsar.cdb.cli.record.RECORD_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.cli.record.RecordChoice
import com.mitsinsar.cdb.cli.record.RecordFlagValues
import com.mitsinsar.cdb.cli.record.RecordOutput
import com.mitsinsar.cdb.cli.record.RecordSettings
import com.mitsinsar.cdb.cli.record.chooseRecord
import com.mitsinsar.cdb.cli.record.formatNameOf
import com.mitsinsar.cdb.cli.record.recordedJson
import com.mitsinsar.cdb.cli.record.recordedText
import com.mitsinsar.cdb.cli.screenshot.absolutePathOf
import com.mitsinsar.cdb.mcp.tools.cdb.RecordAction
import com.mitsinsar.cdb.mcp.tools.cdb.RecordRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import java.nio.file.Path

private const val RECORDING_STATE = "recording"
private const val EARLIER_FIELD = "earlier"

internal fun recordAnswer(
    request: RecordRequest,
    recorder: McpRecorder,
): ToolAnswer =
    when (request.action) {
        RecordAction.START -> startAnswer(request, recorder)
        RecordAction.STOP -> stopAnswer(recorder.stop())
    }

private fun startAnswer(
    request: RecordRequest,
    recorder: McpRecorder,
): ToolAnswer =
    when (val choice = chooseRecord(flagValuesOf(request), MCP_RECORD_NAMES)) {
        is RecordChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
        is RecordChoice.Chosen -> startedAnswer(recorder.start(request.app, choice.settings))
    }

private fun flagValuesOf(request: RecordRequest): RecordFlagValues =
    RecordFlagValues(
        gif = request.output?.let(Path::of),
        frames = request.frames?.let(Path::of),
        window = windowOf(request.window),
        fps = request.fps ?: RECORD_DEFAULT_FPS,
        timeoutMs = request.timeoutMs ?: RECORD_DEFAULT_TIMEOUT_MS,
    )

private fun startedAnswer(start: RecordingStart): ToolAnswer =
    when (start) {
        is RecordingStart.Started -> {
            recordingAnswer(start)
        }

        is RecordingStart.AlreadyRecording -> {
            ToolAnswer.Failed(
                McpRecordText.alreadyRecording(absolutePathOf(start.path)),
            )
        }

        is RecordingStart.Refused -> {
            failedWith(start.failure)
        }
    }

internal fun recordingAnswer(started: RecordingStart.Started): ToolAnswer {
    val settings = started.settings
    val path = absolutePathOf(pathOf(settings.output))
    val json = JsonObject(recordingJson(path, settings).fields + earlierJson(started.earlier))
    val text = McpRecordText.recording(started.appLabel, path, settings)
    return succeeded(text, json, listOfNotNull(earlierNote(started.earlier)))
}

private fun recordingJson(
    path: Path,
    settings: RecordSettings,
): JsonObject =
    JsonObject(
        mapOf(
            "state" to JsonString(RECORDING_STATE),
            "path" to JsonString(path.toString()),
            "format" to JsonString(formatNameOf(settings.output)),
            "fps" to jsonNumber(settings.fps.toLong()),
            "timeoutMs" to jsonNumber(settings.timeoutMs),
        ),
    )

private fun earlierJson(earlier: RecordingStop): Map<String, JsonValue> {
    if (earlier !is RecordingStop.Finished) return emptyMap()
    return mapOf(EARLIER_FIELD to recordedJson(earlier.recorded))
}

private fun earlierNote(earlier: RecordingStop): String? =
    when (earlier) {
        is RecordingStop.Finished -> McpRecordText.earlierStopped(recordedText(earlier.recorded))
        is RecordingStop.Failed -> McpRecordText.earlierStopped(failureText(earlier.failure))
        RecordingStop.NothingRecorded -> null
    }

private fun pathOf(output: RecordOutput): Path =
    when (output) {
        is RecordOutput.Gif -> output.path
        is RecordOutput.Frames -> output.folder
    }

private fun stopAnswer(stop: RecordingStop): ToolAnswer =
    when (stop) {
        is RecordingStop.Finished -> succeeded(recordedText(stop.recorded), recordedJson(stop.recorded), stop.notes)
        is RecordingStop.Failed -> failedWith(stop.failure)
        RecordingStop.NothingRecorded -> ToolAnswer.Failed(McpRecordText.NOTHING_RECORDED)
    }
