package com.mitsinsar.cdb.cli.launch

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.assumePathsCanHoldDoubleQuotes
import com.mitsinsar.cdb.cli.assumePosixFileSystem
import com.mitsinsar.cdb.cli.environment.CLI_ENVIRONMENT_NAMES
import com.mitsinsar.cdb.cli.environment.EnvironmentText
import com.mitsinsar.cdb.cli.environment.MAC_OS
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.bundle.JvmPids
import com.mitsinsar.cdb.cli.launch.bundle.LaunchedJvmAttach
import com.mitsinsar.cdb.cli.launch.gradle.GradleLaunchText
import com.mitsinsar.cdb.cli.launch.gradle.gradleInitScriptFile
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.selection.noDiagnosis
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit

private const val SLEEP_SECONDS = "60"
private const val SLEEP_PROGRAM = "sleep"
private const val WINDOWS_PROGRAM_SUFFIX = ".exe"
private const val CHILD_EXIT_TIMEOUT_MS = 10_000L
private const val OWNER_ALL = "rwx------"
private const val SLEEPING_WRAPPER = "#!/bin/sh\nexec /bin/sleep $SLEEP_SECONDS\n"
private const val FAILING_WRAPPER = "#!/bin/sh\nexit 1\n"
private const val LAUNCHER_OUTPUT = "the bundle is broken"
private const val LOUD_FAILING_WRAPPER = "#!/bin/sh\necho $LAUNCHER_OUTPUT\nexit 1\n"

class LaunchCommandTest {
    @TempDir
    lateinit var home: Path

    private val records by lazy { LaunchRecordStore(home) {} }
    private val agentJar by lazy { Files.createFile(home.resolve("cdb-agent.jar")) }
    private val pluginJar by lazy { Files.createFile(home.resolve("cdb-gradle-plugin.jar")) }
    private var launchedJvmAttach: LaunchedJvmAttach = StubLaunchedJvmAttach(JvmPids.Listed(emptySet()))

    @Test
    fun `shows the packaged app form in help`() {
        val result = run(listOf("launch", "--help"))

        val help = result.stdout.replace(Regex("\\s+"), " ")
        assertTrue(help.contains("cdb launch /Applications/MyApp.app"), help)
        assertTrue(help.contains("The packaged app to launch"), help)
        assertTrue(help.contains("--jar, --main and a packaged app"), help)
        assertTrue(help.contains("--gradle or a packaged app"), help)
    }

    @Test
    fun `refuses attach with json`() {
        val result = run(listOf("launch", "--attach", "--json", "--jar", "app.jar"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchText.ATTACH_WITH_JSON), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses two target forms`() {
        val result = run(listOf("launch", "--jar", "app.jar", "--", "java", "-jar", "app.jar"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchTargetText.oneTarget(LAUNCH_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses an empty command`() {
        val result = run(listOf("launch", "--inject", "javaagent", "--"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchTargetText.oneTarget(LAUNCH_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses a main class without a classpath`() {
        val result = run(listOf("launch", "--main", "com.example.MainKt"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchTargetText.classpathWithMain(LAUNCH_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses an app argument with a command`() {
        val result = run(listOf("launch", "--arg", "one", "--", "./bin/MyApp"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchTargetText.argAndJavaNeedJar(LAUNCH_FLAGS)), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses an environment change without a key`() {
        val result = run(listOf("launch", "--env", "=value", "--jar", "app.jar"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchText.notKeyValue("=value")), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses a locale that is not a tag before starting anything`() {
        val result = run(listOf("launch", "--locale", "german", "--jar", "app.jar"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(
            result.stderr.contains(EnvironmentText(CLI_ENVIRONMENT_NAMES).notALocale("german")),
            "Stderr: ${result.stderr}",
        )
        assertEquals(emptyList<LaunchRecord>(), records.list())
    }

    @Test
    fun `refuses an installer before starting it`() {
        val result = run(listOf("launch", "--", "/Downloads/MyApp.dmg"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("Install the app"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `refuses a packaged app that does not exist before starting anything`() {
        val result = run(listOf("launch", "/nonexistent/My.app"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(BundleText.noApp("/nonexistent/My.app") + "\n", result.stderr)
        assertEquals(emptyList<LaunchRecord>(), records.list())
    }

    @ParameterizedTest
    @ValueSource(strings = ["--main", "--jar", "--classpath", "--gradle", "--task", "--gradle-arg", "--inject"])
    fun `refuses --main and the other flags a bundle cannot take`(flag: String) {
        val bundle = writeSampleBundle(home, appJavaVersion = "17")

        val result = run(listOf("launch") + bundleRefusedFlags.getValue(flag) + listOf("--", bundle.toString()))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(BundleText.notWithBundle(flag)), result.stderr)
    }

    @Test
    fun `refuses more than one command word with a bundle`() {
        val bundle = writeSampleBundle(home, appJavaVersion = "17")

        val result = run(listOf("launch", "--", bundle.toString(), "--flag"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(
            result.stderr.contains(BundleText.bundleAlone(LAUNCH_FLAGS.command, LAUNCH_FLAGS.args)),
            result.stderr,
        )
    }

    private val bundleRefusedFlags =
        mapOf(
            "--main" to listOf("--main", "com.example.MainKt"),
            "--jar" to listOf("--jar", "app.jar"),
            "--classpath" to listOf("--classpath", "lib/*"),
            "--gradle" to listOf("--gradle"),
            "--task" to listOf("--task", "run"),
            "--gradle-arg" to listOf("--gradle-arg=--offline"),
            "--inject" to listOf("--inject", "env"),
        )

    @Test
    fun `refuses to launch without an agent jar`() {
        val result = run(listOf("launch", "--jar", "app.jar"), bundledAgent = null)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(LaunchText.NO_AGENT + "\n", result.stderr)
    }

    @Test
    fun `refuses an agent path with a double quote`() {
        assumePathsCanHoldDoubleQuotes()
        val quotedAgent = Files.createFile(home.resolve("cdb\"agent.jar"))

        val result = run(listOf("launch", "--jar", "app.jar"), bundledAgent = quotedAgent)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(LaunchText.agentPathHasQuote(quotedAgent.toString()) + "\n", result.stderr)
    }

    @Test
    fun `refuses a name with a double quote when java options carry it`() {
        val result = run(listOf("launch", "--name", "My \"App\"", "--", "./bin/MyApp"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(LaunchText.quoteInJavaOptions("--name", "My \"App\"") + "\n", result.stderr)
    }

    @Test
    fun `refuses a jvm arg with a double quote when java options carry it`() {
        val result = run(listOf("launch", "--jvm-arg", "-Dx=\"a\"", "--", "./bin/MyApp"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(LaunchText.quoteInJavaOptions("--jvm-arg", "-Dx=\"a\"") + "\n", result.stderr)
    }

    @Test
    fun `refuses a data dir with a double quote when java options carry it`() {
        assumePathsCanHoldDoubleQuotes()
        val result =
            run(listOf("launch", "--data-dir", "/data/\"x\"", "--inject", "env", "--", "java", "-jar", "a.jar"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(LaunchText.quoteInJavaOptions("--data-dir", "/data/\"x\"") + "\n", result.stderr)
    }

    @Test
    fun `refuses --gradle when no folder up to the root holds gradlew`() {
        val project = Files.createDirectories(home.resolve("project"))

        val result = run(listOf("launch", "--gradle", "--cwd", project.toString()))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(GradleLaunchText.noWrapper("gradlew", project.toString()) + "\n", result.stderr)
    }

    @Test
    fun `refuses --gradle with --agent`() {
        val result = run(listOf("launch", "--gradle", "--agent", agentJar.toString()))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchTargetText.notWithGradle("--agent", LAUNCH_FLAGS)), result.stderr)
    }

    @Test
    fun `refuses --gradle with --inject`() {
        val result = run(listOf("launch", "--gradle", "--inject", "env"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LaunchTargetText.notWithGradle("--inject", LAUNCH_FLAGS)), result.stderr)
    }

    @Test
    fun `refuses --gradle without a bundled gradle plugin`() {
        val result = run(listOf("launch", "--gradle"), bundledPlugin = null)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals(GradleLaunchText.NO_PLUGIN + "\n", result.stderr)
    }

    @Test
    fun `stops the app when the apps folder cannot be read`() {
        val result = runWithUnreadableApps(listOf("launch", "--", "sleep", SLEEP_SECONDS))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals(emptyList<ProcessHandle>(), sleepingChildren())
    }

    @Test
    fun `warns that jvms of the launch may still run when the apps folder cannot be read`() {
        val result = runWithUnreadableApps(listOf("launch", "--", "sleep", SLEEP_SECONDS))

        assertTrue(result.stderr.contains("Other JVMs of this launch may still be running"), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains(home.toString()), "Stderr: ${result.stderr}")
    }

    @Test
    fun `keeps the app with keep on failure when the apps folder cannot be read`() {
        val result = runWithUnreadableApps(listOf("launch", "--keep-on-failure", "--", "sleep", SLEEP_SECONDS))
        val kept = sleepingChildren()
        stopAndAwait(kept)

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals(1, kept.size)
    }

    @Test
    fun `deletes the log when the command cannot start`() {
        val result = run(listOf("launch", "--", home.resolve("no-such-command").toString()))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals(emptyList<Path>(), Files.list(home.resolve("logs")).use { logs -> logs.toList() })
    }

    @Test
    fun `deletes the init script when gradle cannot start`() {
        val project = projectWithUnrunnableWrapper()

        val result = run(listOf("launch", "--gradle", "--cwd", project.toString()))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertFalse(Files.exists(gradleInitScriptFile(home, "launch-1")), "Stderr: ${result.stderr}")
    }

    @Test
    fun `deletes the init script when the log cannot be created`() {
        val project = projectWithUnrunnableWrapper()
        val logUnderFile = Files.createFile(home.resolve("not-a-folder")).resolve("app.log")

        val result = run(listOf("launch", "--gradle", "--cwd", project.toString(), "--log", logUnderFile.toString()))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertFalse(Files.exists(gradleInitScriptFile(home, "launch-1")), "Stderr: ${result.stderr}")
    }

    @Test
    fun `deletes the init script when the gradle launch is ready`() {
        val project = projectWithWrapper(SLEEPING_WRAPPER)
        writePortFile(home, samplePortFile(pid = 4812L, name = "Notes").copy(launchId = "launch-1"))

        val result = run(listOf("launch", "--gradle", "--cwd", project.toString(), "--until", "agent"))
        stopAndAwait(sleepingChildren())

        assertEquals(ExitCode.DONE.value, result.statusCode, "Stderr: ${result.stderr}")
        assertFalse(Files.exists(gradleInitScriptFile(home, "launch-1")), "Stderr: ${result.stderr}")
    }

    @Test
    fun `deletes the init script when the gradle build fails`() {
        val project = projectWithWrapper(FAILING_WRAPPER)

        val result = run(listOf("launch", "--gradle", "--cwd", project.toString()))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertFalse(Files.exists(gradleInitScriptFile(home, "launch-1")), "Stderr: ${result.stderr}")
    }

    @Test
    fun `keeps the init script with keep on failure when the gradle build is still running`() {
        val project = projectWithWrapper(SLEEPING_WRAPPER)

        val result =
            runWithUnreadableApps(listOf("launch", "--gradle", "--cwd", project.toString(), "--keep-on-failure"))
        stopAndAwait(sleepingChildren())

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(Files.exists(gradleInitScriptFile(home, "launch-1")), "Stderr: ${result.stderr}")
    }

    @Test
    fun `runs java from the java home given with env`() {
        val javaHome = home.resolve("no-such-jdk")

        val result = run(listOf("launch", "--env", "JAVA_HOME=$javaHome", "--jar", "app.jar"))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(
            result.stderr.contains(javaHome.resolve("bin").resolve("java").toString()),
            "Stderr: ${result.stderr}",
        )
    }

    @Test
    fun `records a ready launch`() {
        writePortFile(home, samplePortFile(pid = 4812L, name = "Notes").copy(launchId = "launch-1"))

        val result = run(listOf("launch", "--until", "agent", "--", "sleep", SLEEP_SECONDS))
        stopAndAwait(sleepingChildren())

        assertEquals(ExitCode.DONE.value, result.statusCode, "Stderr: ${result.stderr}")
        val record = records.list().singleOrNull()
        assertEquals("Notes", record?.name)
        assertEquals(listOf("sleep", SLEEP_SECONDS), record?.launch?.command)
    }

    @Test
    fun `records nothing when the launch fails`() {
        val result = run(listOf("launch", "--", home.resolve("no-such-command").toString()))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals(emptyList<LaunchRecord>(), records.list())
    }

    @Test
    fun `stops the launcher when cdb cannot attach to its own runtime`() {
        launchedJvmAttach = StubLaunchedJvmAttach(JvmPids.Unavailable(CommandFailure(ExitCode.NO_APP, "no jdk.attach")))

        val result = run(listOf("launch", "--own-runtime", bundleLaunching(SLEEPING_WRAPPER)))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains("no jdk.attach"), "Stderr: ${result.stderr}")
        assertEquals(emptyList<ProcessHandle>(), sleepingChildren())
    }

    @Test
    fun `reports the launcher's early exit with its output`() {
        val result = run(listOf("launch", "--own-runtime", bundleLaunching(LOUD_FAILING_WRAPPER)))

        assertEquals(ExitCode.NO_APP.value, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains(LaunchOutcomeText.exitedEarly(1)), "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains(LAUNCHER_OUTPUT), "Stderr: ${result.stderr}")
    }

    private fun bundleLaunching(script: String): String {
        assumePosixFileSystem()
        val bundle = writeSampleBundle(home, appJavaVersion = "21")
        val launcher = Files.writeString(bundle.resolve("Contents/MacOS/$SAMPLE_BUNDLE_NAME"), script)
        Files.setPosixFilePermissions(launcher, PosixFilePermissions.fromString(OWNER_ALL))
        return bundle.toString()
    }

    private fun runWithUnreadableApps(arguments: List<String>): CliktCommandTestResult {
        assumePosixFileSystem()
        val apps = Files.createDirectories(PortFileLocation.appsDirectory(home))
        Files.setPosixFilePermissions(apps, emptySet())
        try {
            return run(arguments)
        } finally {
            Files.setPosixFilePermissions(apps, PosixFilePermissions.fromString(OWNER_ALL))
        }
    }

    private fun projectWithUnrunnableWrapper(): Path {
        val project = Files.createDirectories(home.resolve("project"))
        Files.createFile(project.resolve("gradlew"))
        return project
    }

    private fun projectWithWrapper(script: String): Path {
        assumePosixFileSystem()
        val project = Files.createDirectories(home.resolve("project"))
        val wrapper = Files.writeString(project.resolve("gradlew"), script)
        Files.setPosixFilePermissions(wrapper, PosixFilePermissions.fromString(OWNER_ALL))
        return project
    }

    private fun sleepingChildren(): List<ProcessHandle> =
        ProcessHandle
            .current()
            .children()
            .filter { child ->
                child.isAlive && programNameOf(child) == SLEEP_PROGRAM
            }.toList()

    private fun programNameOf(child: ProcessHandle): String {
        val command = child.info().command().orElse("")
        return Path
            .of(command)
            .fileName
            ?.toString()
            .orEmpty()
            .removeSuffix(WINDOWS_PROGRAM_SUFFIX)
    }

    // A child still exiting keeps its log open, and Windows cannot delete an open file from the temporary folder.
    private fun stopAndAwait(children: List<ProcessHandle>) {
        children.forEach(ProcessHandle::destroyForcibly)
        children.forEach { child -> child.onExit().get(CHILD_EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS) }
    }

    private fun run(
        arguments: List<String>,
        bundledAgent: Path? = agentJar,
        bundledPlugin: Path? = pluginJar,
    ): CliktCommandTestResult {
        val environment =
            LaunchEnvironment(
                variables = emptyMap(),
                bundledAgent = bundledAgent,
                bundledPlugin = bundledPlugin,
                clock = { 0L },
                pause = { _ -> },
                newLaunchId = { "launch-1" },
                isStderrTerminal = false,
                osName = MAC_OS,
                launchedJvmAttach = launchedJvmAttach,
            )
        val setup =
            LaunchCommandSetup({ _, _ -> ClientResult.Refused("unused") }, environment, records, noDiagnosis)
        val launch = LaunchCommand(allAliveAppDirectory(home), setup)
        val command = CdbCommand().subcommands(launch)
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
