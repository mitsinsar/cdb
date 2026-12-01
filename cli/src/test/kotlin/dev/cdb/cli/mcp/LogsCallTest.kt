package dev.cdb.cli.mcp

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.launch.defaultLogFile
import dev.cdb.cli.logcat.LogcatText
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.writePortFile
import dev.cdb.mcp.tools.cdb.LogsRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val LAUNCH_ID = "launch-1"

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
    fun `rejects regex without grep`() {
        val answer = logs(LogsRequest(regex = true))

        assertEquals(ToolAnswer.InvalidArguments(LogcatText.REGEX_NEEDS_GREP), answer)
    }

    private fun logs(request: LogsRequest): ToolAnswer =
        cliToolsAnswering(home) { ClientResult.Refused("not asked") }.logs(request)

    private fun writeLaunchedApp(logText: String) {
        writePortFile(home, samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = LAUNCH_ID))
        val log = defaultLogFile(home, LAUNCH_ID)
        Files.createDirectories(log.parent)
        Files.writeString(log, logText)
    }
}
