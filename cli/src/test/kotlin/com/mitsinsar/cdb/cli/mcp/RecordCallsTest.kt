package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.record.RecordOutput
import com.mitsinsar.cdb.cli.record.RecordSettings
import com.mitsinsar.cdb.cli.record.RecordSummary
import com.mitsinsar.cdb.cli.record.Recorded
import com.mitsinsar.cdb.cli.record.StopReason
import com.mitsinsar.cdb.cli.record.recordedJson
import com.mitsinsar.cdb.cli.record.recordedText
import com.mitsinsar.cdb.cli.record.solidPng
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.RecordAction
import com.mitsinsar.cdb.mcp.tools.cdb.RecordRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64

class RecordCallsTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var outputFolder: Path

    private val gif by lazy { outputFolder.resolve("flow.gif") }
    private val start by lazy {
        RecordRequest(RecordAction.START, output = gif.toString(), timeoutMs = 1_000L)
    }

    @Test
    fun `refuses both output and frames`() {
        val request = start.copy(frames = outputFolder.resolve("frames").toString())

        val answer = recordingTools().use { tools -> tools.record(request) }

        assertEquals(ToolAnswer.InvalidArguments("Give exactly one of \"output\" and \"frames\"."), answer)
    }

    @Test
    fun `names the output parameter in its example when the output is a folder`() {
        Files.createDirectory(gif)

        val answer = recordingTools().use { tools -> tools.record(start) }

        val expected = "$gif is a folder. Give a GIF file with \"output\", for example \"output\": \"demo.gif\"."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `answers the recording it started`() {
        val answer = recordingTools().use { tools -> tools.record(start) } as ToolAnswer.Succeeded

        val expectedText =
            "Recording Notes (pid 101) to $gif at 10 frames a second, for at most 1s. " +
                "Call record with action stop to finish."
        assertEquals(expectedText, answer.text)
        val expectedJson =
            JsonObject(
                mapOf(
                    "state" to JsonString("recording"),
                    "path" to JsonString(gif.toString()),
                    "format" to JsonString("gif"),
                    "fps" to JsonNumber(10.0),
                    "timeoutMs" to JsonNumber(1_000.0),
                ),
            )
        assertEquals(expectedJson, answer.json)
    }

    @Test
    fun `adds the summary of an earlier recording that had stopped to the start answer`() {
        val settings = RecordSettings(RecordOutput.Gif(gif), window = null, fps = 10, timeoutMs = 1_000L)
        val earlierGif = outputFolder.resolve("earlier.gif")
        val summary = RecordSummary(3, 1_000L, StopReason.TIMEOUT, 2.0)
        val earlier = Recorded(earlierGif, RecordOutput.Gif(earlierGif), summary, 20, 10)
        val started = RecordingStart.Started("Notes (pid 101)", settings, RecordingStop.Finished(earlier, emptyList()))

        val answer = recordingAnswer(started) as ToolAnswer.Succeeded

        assertTrue(answer.text.endsWith("\nAn earlier recording had already stopped: ${recordedText(earlier)}"))
        assertEquals(recordedJson(earlier), (answer.json as JsonObject).fields["earlier"])
    }

    @Test
    fun `answers the cli's json on stop`() {
        val answer =
            recordingTools().use { tools ->
                tools.record(start)
                tools.record(RecordRequest(RecordAction.STOP))
            }

        val json = (answer as ToolAnswer.Succeeded).json as JsonObject
        val cliFields =
            listOf("path", "format", "frames", "durationMs", "width", "height", "scale", "stoppedBy", "failedFrames")
        assertEquals(cliFields, json.fields.keys.toList())
        assertEquals(JsonString(gif.toString()), json.fields["path"])
    }

    @Test
    fun `says nothing is recorded`() {
        val answer = recordingTools().use { tools -> tools.record(RecordRequest(RecordAction.STOP)) }

        assertEquals(ToolAnswer.Failed("Nothing is being recorded. Start with record action start."), answer)
    }

    private fun recordingTools(): RecordingFixture {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes"))
        val info = CommandResult.InfoResult("0.11.0", windowCount = 1, SLICE_ONE_COMMANDS, features = emptyList())
        return cliToolsRecording(home) { command ->
            when (command) {
                Command.Info -> answered(info)
                else -> answered(frame())
            }
        }
    }

    private fun frame(): CommandResult.ScreenshotResult {
        val png = Base64.getEncoder().encodeToString(solidPng(20, 10, 0xFFFF0000.toInt()))
        return CommandResult.ScreenshotResult(png, 20, 10, 2.0, CaptureMethod.SKIKO_SNAPSHOT)
    }

    private fun answered(result: CommandResult) = ClientResult.Answered(Response.Outcome.Success(result))
}
