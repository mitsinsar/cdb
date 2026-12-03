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
import com.mitsinsar.cdb.cli.launch.SAMPLE_BUNDLE_NAME
import com.mitsinsar.cdb.cli.launch.StubLaunchedJvmAttach
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.bundle.JvmPids
import com.mitsinsar.cdb.cli.launch.writeSampleBundle
import com.mitsinsar.cdb.cli.launch.writeSampleJdk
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
    fun `refuses a command that names a packaged app that does not exist`() {
        val missing = temp.resolve("Typo.app").toString()

        val answer = call().launch(LaunchRequest(command = listOf(missing)))

        assertEquals(ToolAnswer.Failed(BundleText.noApp(missing)), answer)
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

    @Test
    fun `runs the bundle on the JAVA_HOME given in env`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val javaHome = writeSampleJdk(temp, javaVersion = "21.0.2").parent.parent

        call().launch(LaunchRequest(bundle = bundle.toString(), env = mapOf("JAVA_HOME" to javaHome.toString())))

        assertEquals(
            javaHome.resolve("bin/java").toString(),
            launched
                .single()
                .first.options.java,
        )
    }

    @Test
    fun `checks the JAVA_HOME given in env against the app's java`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21.0.2")
        val javaHome = writeSampleJdk(temp, javaVersion = "17.0.9").parent.parent
        val java = javaHome.resolve("bin/java")

        val answer = call().launch(LaunchRequest(bundle = bundle.toString(), env = mapOf("JAVA_HOME" to "$javaHome")))

        val expected =
            "$SAMPLE_BUNDLE_NAME was built for Java 21; $java is Java 17. " +
                "Pass JAVA_HOME of a newer JDK in \"env\"."
        assertEquals(ToolAnswer.Failed(expected), answer)
        assertEquals(0, launched.size)
    }

    @Test
    fun `names the copy parameter when it is given with own runtime`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")

        val answer = call().launch(LaunchRequest(bundle = bundle.toString(), ownRuntime = true, copy = true))

        assertEquals(ToolAnswer.InvalidArguments(notWithOwnRuntime("\"copy\"")), answer)
    }

    @Test
    fun `names the jvm args parameter when it is given with own runtime`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val request = LaunchRequest(bundle = bundle.toString(), ownRuntime = true, jvmArgs = listOf("-Da"))

        val answer = call().launch(request)

        assertEquals(ToolAnswer.InvalidArguments(notWithOwnRuntime("\"jvmArgs\"")), answer)
    }

    @Test
    fun `names the data dir parameter when it is given with own runtime`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")

        val answer = call().launch(LaunchRequest(bundle = bundle.toString(), ownRuntime = true, dataDir = "data"))

        assertEquals(ToolAnswer.InvalidArguments(notWithOwnRuntime("\"dataDir\"")), answer)
    }

    @Test
    fun `names the locale parameter when it is given with own runtime`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")

        val answer = call().launch(LaunchRequest(bundle = bundle.toString(), ownRuntime = true, locale = "de-DE"))

        assertEquals(ToolAnswer.InvalidArguments(notWithOwnRuntime("\"locale\"")), answer)
    }

    @Test
    fun `names the own runtime parameter when no bundle is given`() {
        val answer = call().launch(LaunchRequest(jar = "app.jar", ownRuntime = true))

        val expected = "\"ownRuntime\" starts a packaged app's own launcher, so it needs a packaged app to launch."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `names the copy parameter when no bundle is given`() {
        val answer = call().launch(LaunchRequest(jar = "app.jar", copy = true))

        val expected = "\"copy\" copies a packaged app's folder, so it needs a packaged app to launch."
        assertEquals(ToolAnswer.InvalidArguments(expected), answer)
    }

    @Test
    fun `names the own runtime parameter when the runtime has no java instrument`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17", modules = "java.base java.desktop")

        val answer = call().launch(LaunchRequest(bundle = bundle.toString(), ownRuntime = true))

        val expected =
            "$SAMPLE_BUNDLE_NAME's runtime has no java.instrument, so the agent cannot load into it. " +
                "Run it on a full JDK: drop \"ownRuntime\"."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    private fun notWithOwnRuntime(parameter: String): String =
        "$parameter cannot be combined with \"ownRuntime\": the app's own launcher starts its JVM, " +
            "and cdb only loads the agent into it afterwards. Drop $parameter, or drop \"ownRuntime\" " +
            "to run the app on a full JDK."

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
