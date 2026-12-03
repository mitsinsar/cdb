package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.mcp.tools.cdb.CDB_TOOL_NAMES
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

class McpHooksTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the state and open tools`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val names = withMcp(sample, cdbHome) { mcp -> toolNamesOf(mcp.request("tools/list")) }

        assertEquals(CDB_TOOL_NAMES, names)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads the counter before and after a tap`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val values =
            withMcp(sample, cdbHome) { mcp ->
                val before = textOf(succeeded(mcp.callTool("state", """{"name":"counter"}""")))
                succeeded(mcp.callTool("tap", """{"text":"Increment"}"""))
                succeeded(mcp.callTool("wait", """{"text":"Count: 1"}"""))
                listOf(before, textOf(succeeded(mcp.callTool("state", """{"name":"counter"}"""))))
            }

        assertEquals(listOf("0", "1"), values)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers every state as structured content`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val structured =
            withMcp(sample, cdbHome) { mcp -> succeeded(mcp.callTool("state")).fields["structuredContent"] }

        val states = (structured as JsonObject).fields["states"].toString()
        assertTrue(listOf("counter", "dialogOpen", "lastLink").all { name -> name in states }, "States: $states")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `fails for a misspelled state`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val answer = withMcp(sample, cdbHome) { mcp -> mcp.callTool("state", """{"name":"countr"}""") }

        assertEquals(JsonBoolean(true), answer.fields["isError"], "Result: $answer")
        assertTrue("Closest: \"counter\"" in textOf(answer), "Result: $answer")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `opens the dialog through a link`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (listed, windows) =
            withMcp(sample, cdbHome) { mcp ->
                val listed = textOf(succeeded(mcp.callTool("open")))
                succeeded(mcp.callTool("open", """{"link":"$DIALOG_LINK"}"""))
                listed to awaitWindowLines(cdbHome, count = 2)
            }

        assertEquals("route  dialog\nlinks  handled by the app", listed)
        assertTrue(windows.any { line -> "\"$DIALOG_TITLE\"" in line }, "Windows: $windows")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `opens the dialog through its route`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (opened, windows) =
            withMcp(sample, cdbHome) { mcp ->
                textOf(succeeded(mcp.callTool("open", """{"route":"dialog"}"""))) to
                    awaitWindowLines(cdbHome, count = 2)
            }

        assertTrue(opened.startsWith("Opened dialog in "), "Opened: $opened")
        assertTrue(windows.any { line -> "\"$DIALOG_TITLE\"" in line }, "Windows: $windows")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `fails for a route the sample does not register`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val answer = withMcp(sample, cdbHome) { mcp -> mcp.callTool("open", """{"route":"nowhere"}""") }

        assertEquals(JsonBoolean(true), answer.fields["isError"], "Result: $answer")
        assertTrue(textOf(answer).startsWith("No route \"nowhere\" in "), "Result: $answer")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `says the app registers no state when it has no hooks`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val states = withMcp(SampleLaunch(sample, cdbHome, noHooks)) { mcp -> textOf(succeeded(mcp.callTool("state"))) }

        assertTrue("registers no state." in states, "States: $states")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `says the app registers no routes when it has no hooks`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val listed = withMcp(SampleLaunch(sample, cdbHome, noHooks)) { mcp -> textOf(succeeded(mcp.callTool("open"))) }

        assertTrue("registers no routes and no link handler." in listed, "Listed: $listed")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports a broken reader in a success and a broken handler as an error`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (states, opened) =
            withMcp(SampleLaunch(sample, cdbHome, brokenHooks)) { mcp ->
                textOf(succeeded(mcp.callTool("state"))) to mcp.callTool("open", """{"route":"broken"}""")
            }

        assertTrue("its reader threw $BROKEN_HOOK_MESSAGE." in states, "States: $states")
        assertEquals(JsonBoolean(true), opened.fields["isError"], "Result: $opened")
        assertTrue("threw $BROKEN_HOOK_MESSAGE." in textOf(opened), "Result: $opened")
    }

    private fun <T> withMcp(
        sample: SampleAppBuild,
        cdbHome: Path,
        use: (McpProcess) -> T,
    ): T = withMcp(SampleLaunch(sample, cdbHome), use)

    private fun <T> withMcp(
        launch: SampleLaunch,
        use: (McpProcess) -> T,
    ): T =
        withHookedSample(launch) {
            McpProcess.start(launch.cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)
                use(mcp)
            }
        }
}
