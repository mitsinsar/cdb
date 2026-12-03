package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.record.RECORD_FINISH_WAIT_MS
import com.mitsinsar.cdb.cli.record.RecordSettings
import com.mitsinsar.cdb.cli.record.Recorded
import com.mitsinsar.cdb.cli.record.RecordingRequest
import com.mitsinsar.cdb.cli.record.RecordingTools
import com.mitsinsar.cdb.cli.record.sinkFor
import java.nio.file.Path

internal data class McpRecorderSetup(
    val runner: CommandRunner,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
    val newThread: (String, Runnable) -> Thread,
    val finishWaitMs: Long = RECORD_FINISH_WAIT_MS,
)

internal sealed interface RecordingStart {
    data class Started(
        val appLabel: String,
        val settings: RecordSettings,
        val earlier: RecordingStop = RecordingStop.NothingRecorded,
    ) : RecordingStart

    data class AlreadyRecording(
        val path: Path,
    ) : RecordingStart

    data class Refused(
        val failure: CommandFailure,
    ) : RecordingStart
}

internal sealed interface RecordingStop {
    data class Finished(
        val recorded: Recorded,
        val notes: List<String>,
    ) : RecordingStop

    data class Failed(
        val failure: CommandFailure,
    ) : RecordingStop

    data object NothingRecorded : RecordingStop
}

internal class McpRecorder(
    private val setup: McpRecorderSetup,
) : AutoCloseable {
    private var active: ActiveRecording? = null

    @Synchronized
    fun start(
        app: String?,
        settings: RecordSettings,
    ): RecordingStart {
        val ended = active
        if (ended != null && ended.isRunning) return RecordingStart.AlreadyRecording(ended.sink.path)
        val recording = ActiveRecording(settings, sinkFor(settings.output))
        recording.begin(RecordingRequest(toolsOf(setup), app, settings, recording.sink), setup.newThread)
        val start = recording.awaitFirstFrame()
        if (start !is RecordingStart.Started) return start
        active = recording
        return start.copy(earlier = ended?.stopAndAwait(setup.finishWaitMs) ?: RecordingStop.NothingRecorded)
    }

    @Synchronized
    fun stop(): RecordingStop {
        val recording = active ?: return RecordingStop.NothingRecorded
        active = null
        return recording.stopAndAwait(setup.finishWaitMs)
    }

    @Synchronized
    override fun close() {
        val recording = active ?: return
        active = null
        recording.stopAndAwait(setup.finishWaitMs)
    }
}

private fun toolsOf(setup: McpRecorderSetup): RecordingTools = RecordingTools(setup.runner, setup.clock, setup.pause)
