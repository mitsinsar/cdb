package com.mitsinsar.cdb.integration

import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfSystemProperty
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val COMPILE_KOTLIN_TASK = "compileKotlin"
private const val RUN_TASK_NAME = "run"
private const val READ_ONLY_CACHE_VARIABLE = "GRADLE_RO_DEP_CACHE"
private const val GRADLE_USER_HOME_VARIABLE = "GRADLE_USER_HOME"

// Each test starts a Gradle build with another Kotlin plugin, so they run only on request:
// ./gradlew :integration-tests:test -PconsumerTests --tests '*ConsumerBuildTest*'
@EnabledIfSystemProperty(named = "cdb.consumerTests", matches = "true")
class ConsumerBuildTest {
    private val kotlinFloorVersion = System.getProperty("cdb.consumerKotlinFloorVersion")
    private val kotlinTwoVersion = System.getProperty("cdb.consumerKotlinTwoVersion")

    @Test
    fun `compiles a kotlin one point nine test against the client`(
        @TempDir projectDirectory: Path,
    ) {
        ConsumerBuild.writeKotlinClientProject(projectDirectory, kotlinFloorVersion, stagedCoordinates())

        offlineBuild(projectDirectory, COMPILE_KOTLIN_TASK).build()
    }

    @Test
    fun `compiles a kotlin two point one test against the client`(
        @TempDir projectDirectory: Path,
    ) {
        ConsumerBuild.writeKotlinClientProject(projectDirectory, kotlinTwoVersion, stagedCoordinates())

        offlineBuild(projectDirectory, COMPILE_KOTLIN_TASK).build()
    }

    @Test
    fun `registers state from a java app with cdb-hooks`(
        @TempDir projectDirectory: Path,
    ) {
        ConsumerBuild.writeJavaHooksApp(projectDirectory, stagedCoordinates())

        val output = offlineBuild(projectDirectory, RUN_TASK_NAME).build().output

        assertTrue(output.contains("$HOOKS_APP_OUTPUT_PREFIX[$HOOKS_APP_STATE]"), output)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `runs an app with the agent from the published plugin`(
        sample: SampleAppBuild,
        @TempDir projectDirectory: Path,
        @TempDir cdbHome: Path,
    ) {
        val staged = StagedCoordinates(StagedRepository.root, StagedRepository.versionOf(GRADLE_PLUGIN_ARTIFACT))
        PluginRunBuild.writeResolvingFrom(projectDirectory, sample, staged)

        runAndKillSample(pluginRunner(projectDirectory, cdbHome, RUN_TASK_NAME), cdbHome)
    }

    private fun stagedCoordinates(): StagedCoordinates =
        StagedCoordinates(StagedRepository.root, StagedRepository.versionOf("cdb-client"))

    private fun offlineBuild(
        projectDirectory: Path,
        taskName: String,
    ): GradleRunner =
        GradleRunner
            .create()
            .withProjectDir(projectDirectory.toFile())
            .withEnvironment(System.getenv() + (READ_ONLY_CACHE_VARIABLE to developerCaches().toString()))
            .withArguments(taskName, "--offline")

    // TestKit builds have a Gradle user home of their own, so the developer's dependency cache is offered read-only.
    private fun developerCaches(): Path {
        val gradleUserHome =
            System.getenv(GRADLE_USER_HOME_VARIABLE)?.let { home -> Path.of(home) }
                ?: Path.of(System.getProperty("user.home"), ".gradle")
        return gradleUserHome.resolve("caches")
    }
}
