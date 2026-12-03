package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.launch.defaultLogFile
import com.mitsinsar.cdb.cli.logcat.LogcatText
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.LogsRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.request.COMMAND_LOGS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.LogEntry
import com.mitsinsar.cdb.protocol.response.LogSource
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val LAUNCH_ID = "launch-1"
private const val START = "2026-12-01T10:00:00Z"

class LogsCallTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `answers the last lines and the last sequence number`() {
        writeLaunchedApp("one\ntwo\nthree\n")

        val answer = logs(LogsRequest(limit = 2)) as ToolAnswer.Succeeded

        assertEquals("I two\nI three", answer.text)
        val json = answer.json as JsonObject
        assertEquals(JsonString("launchLog"), json.fields["source"])
        assertEquals(JsonNumber(3.0), json.fields["lastSeq"])
        assertEquals(2, (json.fields["lines"] as JsonArray).items.size)
    }

    @Test
    fun `answers only lines after the given sequence number`() {
        writeLaunchedApp("one\ntwo\nthree\n")

        val answer = logs(LogsRequest(after = 2)) as ToolAnswer.Succeeded

        assertEquals("I three", answer.text)
        assertEquals(JsonNumber(3.0), (answer.json as JsonObject).fields["lastSeq"])
    }

    @Test
    fun `reads from the start when the log has fewer lines than after`() {
        writeLaunchedApp("one\ntwo\nthree\n")

        val answer = logs(LogsRequest(after = 10)) as ToolAnswer.Succeeded

        assertEquals(McpToolText.sourceRestarted(10) + "\nI one\nI two\nI three", answer.text)
        assertEquals(JsonNumber(3.0), (answer.json as JsonObject).fields["lastSeq"])
    }

    @Test
    fun `reads from the start when the agent started a new capture`() {
        writePortFile(home, samplePortFile(pid = 4812L, name = "SampleAppKt"))

        val answer = agentLogs(LogsRequest(after = 1)) as ToolAnswer.Succeeded

        val notes = (answer.json as JsonObject).fields["notes"] as JsonArray
        assertEquals(JsonString(McpToolText.sourceRestarted(1)), notes.items.last())
        assertEquals(JsonNumber(2.0), (answer.json as JsonObject).fields["lastSeq"])
        assertEquals(2, ((answer.json as JsonObject).fields["lines"] as JsonArray).items.size)
    }

    @Test
    fun `rejects regex without grep`() {
        val answer = logs(LogsRequest(regex = true))

        assertEquals(ToolAnswer.InvalidArguments(LogcatText.REGEX_NEEDS_GREP), answer)
    }

    private fun logs(request: LogsRequest): ToolAnswer =
        cliToolsAnswering(home) { ClientResult.Refused("not asked") }.logs(request)

    private fun agentLogs(request: LogsRequest): ToolAnswer =
        cliToolsAnswering(home) { command -> agentAnswer(command) }.logs(request)

    private fun agentAnswer(command: Command): ClientResult =
        when (command) {
            Command.Info -> answered(CommandResult.InfoResult("0.1.0", 1, SLICE_ONE_COMMANDS + COMMAND_LOGS))
            is Command.Logs -> answered(newCapture())
            else -> error("Unexpected command $command")
        }

    private fun newCapture(): CommandResult.LogBatch {
        val entries =
            (1L..2L).map { seq ->
                LogEntry(seq, START, LogSource.STDOUT, null, "main", null, "line $seq", null)
            }
        return CommandResult.LogBatch(entries, hasMore = false, captureStartedAt = START, isNewCapture = true)
    }

    private fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))

    private fun writeLaunchedApp(logText: String) {
        writePortFile(home, samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = LAUNCH_ID))
        val log = defaultLogFile(home, LAUNCH_ID)
        Files.createDirectories(log.parent)
        Files.writeString(log, logText)
    }
}
