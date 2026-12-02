package dev.cdb.cli.mcp

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.record.RECORD_DEFAULT_FPS
import dev.cdb.cli.record.RECORD_DEFAULT_TIMEOUT_MS
import dev.cdb.cli.record.RecordChoice
import dev.cdb.cli.record.RecordFlagValues
import dev.cdb.cli.record.RecordOutput
import dev.cdb.cli.record.RecordSettings
import dev.cdb.cli.record.chooseRecord
import dev.cdb.cli.record.formatNameOf
import dev.cdb.cli.record.recordedJson
import dev.cdb.cli.record.recordedText
import dev.cdb.cli.screenshot.absolutePathOf
import dev.cdb.mcp.tools.cdb.RecordAction
import dev.cdb.mcp.tools.cdb.RecordRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import java.nio.file.Path

private const val RECORDING_STATE = "recording"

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

private fun recordingAnswer(started: RecordingStart.Started): ToolAnswer {
    val settings = started.settings
    val path = absolutePathOf(pathOf(settings.output))
    return ToolAnswer.Succeeded(
        McpRecordText.recording(started.appLabel, path, settings),
        recordingJson(path, settings),
    )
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
