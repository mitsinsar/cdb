package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val SAMPLE_APP_NAME = "SampleAppKt"
private const val READY_TIMEOUT = "100s"
private const val NO_APP_EXIT_CODE = 3
private const val PROMPT_FAILURE_LIMIT_MS = 60_000L
private const val RELEASE_REFUSAL = "a release or packaging task"
private const val LAUNCH_ID_FIELD = "\"launchId\":\""
private const val CHECK_FAILED_EXIT_CODE = 1
private const val PAUSED_TIMEOUT = "30s"
private const val LEFTOVER_EXIT_LIMIT_MS = 10_000L
private const val PAUSE_FILE_PREFIX = "vm.paused."
private const val DAEMON_STARTING = "Starting a Gradle Daemon"
private const val LOGS_FOLDER = "logs"
private val pausedAtStartupJvmArguments = listOf("-XX:+UnlockDiagnosticVMOptions", "-XX:+PauseAtStartup")

class CliLaunchGradleTest {
    private val sample = availableSampleApps().first()

    @Test
    fun `launches the newest sample through its gradle run task`(
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val launched = launchGradle(cdbHome, repositoryRoot.resolve(NEWEST_SAMPLE_FOLDER), readyFlags)
            val devices = runCli(cdbHome, listOf("devices"))
            val tapped = runCli(cdbHome, listOf("tap", "Increment"))

            assertEquals(0, launched.exitCode, "Stderr: ${launched.stderr}")
            assertTrue(devices.stdout.contains(SAMPLE_APP_NAME), "Devices: ${devices.stdout}")
            assertEquals(0, tapped.statusCode, "Stderr: ${tapped.stderr}")
        }
    }

    @Test
    fun `restarts a gradle launch from another folder`(
        @TempDir elsewhere: Path,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val first = launchGradle(cdbHome, repositoryRoot.resolve(NEWEST_SAMPLE_FOLDER), readyFlags)
            val firstPid = livePidOf(cdbHome, first)

            val restarted = runCliProcess(restartRequest(cdbHome, elsewhere))

            assertEquals(0, restarted.exitCode, "Stderr: ${restarted.stderr}")
            val restartedPid = livePidOf(cdbHome, restarted)
            assertNotEquals(firstPid, restartedPid)
            assertEquals(listOf(restartedPid), liveApps(cdbHome).map { app -> app.pid })
            assertEquals(SAMPLE_APP_NAME, liveApps(cdbHome).single().name)
        }
    }

    @Test
    fun `loads the agent when the build applies the application plugin before the cdb plugin`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeApplicationThenCdb(project, sample)

        assertLaunchedOnce(cdbHome, project)
    }

    @Test
    fun `loads the agent when the build applies the application plugin after the cdb plugin`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeCdbThenApplication(project, sample)

        assertLaunchedOnce(cdbHome, project)
    }

    @Test
    fun `loads the agent when the build has a buildSrc folder`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeWithBuildSrc(project, sample)

        assertLaunchedOnce(cdbHome, project)
    }

    @Test
    fun `refuses a release task with the plugin's message`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeReleaseTask(project, sample)

        val launched = withLaunchCleanup(cdbHome) { launchGradle(cdbHome, project, taskFlags(RELEASE_TASK_NAME)) }

        assertEquals(NO_APP_EXIT_CODE, launched.exitCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains(RELEASE_REFUSAL), "Stderr: ${launched.stderr}")
    }

    @Test
    fun `fails at once for a task that is not a JavaExec`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeTaskThatIsNotJavaExec(project)
        val startedAt = System.nanoTime()

        val launched = withLaunchCleanup(cdbHome) { launchGradle(cdbHome, project, taskFlags(HOT_RELOAD_TASK_NAME)) }

        val elapsedMs = (System.nanoTime() - startedAt) / NANOS_PER_MILLI
        assertEquals(NO_APP_EXIT_CODE, launched.exitCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains("no JavaExec task named $HOT_RELOAD_TASK_NAME"), launched.stderr)
        assertTrue(elapsedMs < PROMPT_FAILURE_LIMIT_MS, "Took $elapsedMs ms")
    }

    @Test
    fun `names the cdb task list when the build's own cdb plugin does not list the task`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeUnlistedTask(project, sample)

        val launched = withLaunchCleanup(cdbHome) { launchGradle(cdbHome, project, taskFlags(UNLISTED_TASK_NAME)) }

        assertEquals(NO_APP_EXIT_CODE, launched.exitCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains("does not list $UNLISTED_TASK_NAME"), "Stderr: ${launched.stderr}")
    }

    @Test
    fun `reports gradle's reason when the build fails before the app is ready`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeSourceThatDoesNotCompile(project)
        val startedAt = System.nanoTime()

        val launched = withLaunchCleanup(cdbHome) { launchGradle(cdbHome, project, readyFlags) }

        val elapsedMs = (System.nanoTime() - startedAt) / NANOS_PER_MILLI
        assertEquals(NO_APP_EXIT_CODE, launched.exitCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains("What went wrong"), "Stderr: ${launched.stderr}")
        assertTrue(elapsedMs < PROMPT_FAILURE_LIMIT_MS, "Took $elapsedMs ms")
    }

    @Test
    fun `leaves no app behind when a launch through the gradle daemon times out before the agent is up`(
        @TempDir project: Path,
        @TempDir cdbHome: Path,
    ) {
        GradleLaunchBuild.writeApplication(project, sample)

        withRunningGradleDaemon(project) {
            withLaunchCleanup(cdbHome) {
                val launched = runCliProcess(CliProcessRequest(cdbHome, pausedAppLaunch(project), emptyMap()))

                assertEquals(CHECK_FAILED_EXIT_CODE, launched.exitCode, "Stderr: ${launched.stderr}")
                assertTrue(hasPausedJvm(project), "Stderr: ${launched.stderr}")
                assertFalse(launchLogsOf(cdbHome).contains(DAEMON_STARTING), "Stderr: ${launched.stderr}")
                val hasNothingLeft = awaitCondition(LEFTOVER_EXIT_LIMIT_MS) { processesUsing(cdbHome).isEmpty() }
                assertTrue(hasNothingLeft, "Left running: ${processesUsing(cdbHome).map(::commandLineOf)}")
            }
        }
    }

    private fun assertLaunchedOnce(
        cdbHome: Path,
        project: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val launched = launchGradle(cdbHome, project, readyFlags)
            val launchId = launched.stdout.substringAfter(LAUNCH_ID_FIELD, "").substringBefore('"')

            assertEquals(0, launched.exitCode, "Stderr: ${launched.stderr}")
            assertEquals(listOf(launchId), liveApps(cdbHome).map { app -> app.launchId })
        }
        awaitFilesReleased(project)
    }

    private fun restartRequest(
        cdbHome: Path,
        workingDirectory: Path,
    ): CliProcessRequest =
        CliProcessRequest(cdbHome, listOf("restart", "--json") + readyFlags, emptyMap(), workingDirectory)

    private fun livePidOf(
        cdbHome: Path,
        outcome: ShellOutcome,
    ): Long {
        val launchId = outcome.stdout.substringAfter(LAUNCH_ID_FIELD, "").substringBefore('"')
        return liveApps(cdbHome).single { app -> app.launchId == launchId }.pid
    }

    private fun launchGradle(
        cdbHome: Path,
        project: Path,
        flags: List<String>,
    ): ShellOutcome {
        val noDaemon = listOf("--gradle-arg", "--no-daemon")
        val arguments = listOf("launch", "--json") + gradleFlags(project, hiddenSampleJvmArguments) + noDaemon + flags
        return runCliProcess(CliProcessRequest(cdbHome, arguments, emptyMap()))
    }

    private fun pausedAppLaunch(project: Path): List<String> {
        val jvmArguments = hiddenSampleJvmArguments + pausedAtStartupJvmArguments
        return listOf("launch") + gradleFlags(project, jvmArguments) + listOf("--timeout", PAUSED_TIMEOUT)
    }

    private fun gradleFlags(
        project: Path,
        jvmArguments: List<String>,
    ): List<String> {
        val jvmFlags = jvmArguments.flatMap { argument -> listOf("--jvm-arg", argument) }
        return listOf("--gradle", "--cwd", project.toString(), "--gradle-arg", "--offline") + jvmFlags
    }

    private val readyFlags = listOf("--timeout", READY_TIMEOUT)

    private fun taskFlags(taskName: String): List<String> = listOf("--task", taskName)
}

private const val NANOS_PER_MILLI = 1_000_000L

private fun hasPausedJvm(project: Path): Boolean {
    val fileNames = Files.list(project).use { files -> files.map { file -> file.fileName.toString() }.toList() }
    return fileNames.any { fileName -> fileName.startsWith(PAUSE_FILE_PREFIX) }
}

private fun launchLogsOf(cdbHome: Path): String {
    val logFiles = Files.list(cdbHome.resolve(LOGS_FOLDER)).use { logs -> logs.toList() }
    return logFiles.joinToString("\n", transform = Files::readString)
}

private fun commandLineOf(process: ProcessHandle): String =
    process
        .info()
        .commandLine()
        .orElse("")
