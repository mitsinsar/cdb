package dev.cdb.integration

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.ByteArrayInputStream
import java.nio.file.Path
import java.util.Base64
import javax.imageio.ImageIO

private const val INITIALIZE_PARAMS =
    """{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"test","version":"1"}}"""
private const val TOOL_COUNT = 17
private const val TYPED_TEXT = "hello"
private const val SHORT_WAIT_MS = 3_000
private const val SAMPLE_MAIN_CLASS = "dev.cdb.sample.SampleAppKt"

class McpTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `drives the sample app over mcp`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withSearchField(sample, cdbHome) { app ->
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)
                mcp.send("""{"jsonrpc":"2.0","method":"notifications/initialized"}""")

                assertEquals(TOOL_COUNT, toolsOf(mcp.request("tools/list")).items.size)
                assertTrue(textOf(succeeded(mcp.callTool("devices"))).contains("pid ${app.portFile.pid}"))
                assertTrue(
                    textOf(succeeded(mcp.callTool("dump", """{"filter":"Increment"}"""))).contains("\"Increment\""),
                )
                succeeded(mcp.callTool("tap", """{"text":"Increment"}"""))
                succeeded(mcp.callTool("wait", """{"text":"Count: 1"}"""))
                succeeded(mcp.callTool("scroll", """{"until":"Row 40","inTag":"$ROWS_TAG"}"""))
                succeeded(mcp.callTool("double-tap", """{"tag":"$DOUBLE_TARGET_TAG"}"""))
                succeeded(mcp.callTool("wait", """{"text":"Double-clicks: 1"}"""))
                succeeded(mcp.callTool("type", """{"text":"$TYPED_TEXT","into":"$SEARCH_FIELD_NAME"}"""))
                succeeded(mcp.callTool("key", """{"keys":["enter"]}"""))
                succeeded(mcp.callTool("wait", """{"text":"Searched: $TYPED_TEXT"}"""))
                assertPngImage(succeeded(mcp.callTool("screenshot")))
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds and checks elements over mcp`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withSearchField(sample, cdbHome) {
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)

                val found = textOf(succeeded(mcp.callTool("find", """{"role":"check box"}""")))
                assertTrue(found.contains("[tag=$REMEMBER_TAG]"), "Found: $found")
                succeeded(mcp.callTool("assert", """{"text":"$LOCKED_TEXT","disabled":true}"""))
                val unchecked = """{"tag":"$REMEMBER_TAG","unchecked":true,"timeoutMs":$SHORT_WAIT_MS}"""
                succeeded(mcp.callTool("wait", unchecked))

                val failed = mcp.callTool("assert", """{"tag":"$REMEMBER_TAG","checked":true}""")
                assertEquals(JsonBoolean(true), failed.fields["isError"], "Result: $failed")
                assertTrue(textOf(failed).startsWith("Expected"), "Result: $failed")
                val missing = mcp.callTool("find", """{"text":"No such element"}""")
                assertEquals(JsonBoolean(true), missing.fields["isError"], "Result: $missing")
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits when stdin closes during a wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (remaining, exitCode) =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    mcp.send(callLine(id = 2, "wait", """{"text":"Never shown","timeoutMs":$SHORT_WAIT_MS}"""))
                    mcp.closeInput()
                    mcp.linesUntilEnd() to mcp.awaitExitCode()
                }
            }

        assertEquals(1, remaining.size, "Stdout after the close: $remaining")
        assertEquals(JsonBoolean(true), resultOf(parseObject(remaining.single())).fields["isError"])
        assertEquals(0, exitCode)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `writes nothing but mcp messages to stdout`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val lines =
            withLaunchCleanup(cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("launch", launchArguments(sample)))
                    mcp.callTool("tap", """{"text":"No such element"}""")
                    mcp.callTool("dump", """{"filter":"Count"}""")
                    succeeded(mcp.callTool("kill"))
                    mcp.closeInput()
                    mcp.linesUntilEnd()
                    mcp.stdoutLines()
                }
            }

        assertEquals(5, lines.size, "Stdout: $lines")
        lines.forEach { line -> assertEquals(JsonString("2.0"), parseObject(line).fields["jsonrpc"], line) }
    }

    private fun launchArguments(sample: SampleAppBuild): String =
        """{"classpath":"${sample.classpath}","main":"$SAMPLE_MAIN_CLASS","jvmArgs":[$hiddenJvmArgumentsJson]}"""

    private val hiddenJvmArgumentsJson: String =
        hiddenSampleJvmArguments.joinToString(",") { argument -> "\"$argument\"" }

    private fun callLine(
        id: Int,
        tool: String,
        argumentsJson: String,
    ): String =
        """{"jsonrpc":"2.0","id":$id,"method":"tools/call","params":{"name":"$tool","arguments":$argumentsJson}}"""

    private fun succeeded(result: JsonObject): JsonObject {
        assertEquals(JsonBoolean(false), result.fields["isError"], "Result: $result")
        return result
    }

    private fun toolsOf(answer: JsonObject): JsonArray = resultOf(answer).fields["tools"] as JsonArray

    private fun resultOf(answer: JsonObject): JsonObject = answer.fields["result"] as JsonObject

    private fun contentOf(result: JsonObject): List<JsonObject> =
        (result.fields["content"] as JsonArray).items.map { item -> item as JsonObject }

    private fun textOf(result: JsonObject): String = (contentOf(result).first().fields["text"] as JsonString).value

    private fun assertPngImage(result: JsonObject) {
        val image = contentOf(result).single { item -> item.fields["type"] == JsonString("image") }
        assertEquals(JsonString("image/png"), image.fields["mimeType"])
        val png = Base64.getDecoder().decode((image.fields["data"] as JsonString).value)
        assertNotNull(ImageIO.read(ByteArrayInputStream(png)), "The image content is not a readable PNG")
        assertFalse(textOf(result).isEmpty())
    }
}
