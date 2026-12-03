package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.environment.MAC_OS
import com.mitsinsar.cdb.cli.launch.LaunchEnvironment
import com.mitsinsar.cdb.cli.launch.LaunchResult
import com.mitsinsar.cdb.cli.launch.LaunchSettings
import com.mitsinsar.cdb.cli.launch.LaunchSpec
import com.mitsinsar.cdb.cli.launch.LaunchStorage
import com.mitsinsar.cdb.cli.launch.LaunchTarget
import com.mitsinsar.cdb.cli.launch.StubLaunchedJvmAttach
import com.mitsinsar.cdb.cli.launch.bundle.JvmPids
import com.mitsinsar.cdb.cli.launch.writeSampleBundle
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.mcp.tools.cdb.LaunchRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class LaunchCallTest {
    @TempDir
    lateinit var temp: Path

    private val launched = mutableListOf<Pair<LaunchSpec, LaunchSettings>>()

    @Test
    fun `refuses a bundle that does not exist`() {
        val missing = temp.resolve("Typo.app")

        val answer = call().launch(LaunchRequest(bundle = missing.toString()))

        assertEquals(ToolAnswer.InvalidArguments(McpToolText.notAPackagedApp(missing.toString())), answer)
        assertEquals(0, launched.size)
    }

    @Test
    fun `refuses a bundle that is a plain program`() {
        val program = Files.createFile(temp.resolve("foo"))

        val answer = call().launch(LaunchRequest(bundle = program.toString()))

        assertEquals(ToolAnswer.InvalidArguments(McpToolText.notAPackagedApp(program.toString())), answer)
        assertEquals(0, launched.size)
    }

    @Test
    fun `refuses a bundle given with a command`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")

        val answer = call().launch(LaunchRequest(bundle = bundle.toString(), command = listOf("java")))

        assertEquals(ToolAnswer.InvalidArguments(McpToolText.BUNDLE_OR_COMMAND), answer)
        assertEquals(0, launched.size)
    }

    @Test
    fun `launches a packaged app for a bundle`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")

        call().launch(LaunchRequest(bundle = bundle.toString()))

        assertEquals(bundle, (launched.single().first.target as LaunchTarget.Bundle).bundle.root)
    }

    private fun call(): LaunchCall {
        val environment =
            LaunchEnvironment(
                variables = emptyMap(),
                bundledAgent = temp.resolve("cdb-agent.jar"),
                bundledPlugin = null,
                clock = { 0L },
                pause = { _ -> },
                newLaunchId = { "launch-1" },
                isStderrTerminal = false,
                osName = MAC_OS,
                launchedJvmAttach = StubLaunchedJvmAttach(JvmPids.Listed(emptySet())),
            )
        val storage = LaunchStorage(temp.resolve("home"), LaunchRecordStore(temp.resolve("home")) {})
        return LaunchCall(::recordLaunchSpec, environment, storage)
    }

    private fun recordLaunchSpec(
        spec: LaunchSpec,
        settings: LaunchSettings,
    ): LaunchResult {
        launched += spec to settings
        return LaunchResult.Failed(CommandFailure(ExitCode.CHECK_FAILED, "not started"))
    }
}
