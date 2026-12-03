package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.gradle.GradleTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Files
import java.nio.file.Path

class LaunchTargetChoiceTest {
    private val noFlags = TargetFlags(null, null, null, emptyList(), null, emptyList(), false, null, emptyList())
    private val workingDirectory = Path.of("/work").toAbsolutePath()
    private val gradleFlags = noFlags.copy(isGradle = true)

    @Test
    fun `chooses a gradle target with the run task by default`() {
        val choice = chooseTarget(gradleFlags, LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.GradleChosen(GradleTask(null, "run"), emptyList(), emptyList()), choice)
    }

    @Test
    fun `chooses the given task with gradle and app arguments`() {
        val flags = gradleFlags.copy(task = ":desktopApp:runDemo", gradleArgs = listOf("--offline"), args = listOf("a"))

        val choice = chooseTarget(flags, LAUNCH_FLAGS, workingDirectory)

        val task = GradleTask(":desktopApp", "runDemo")
        assertEquals(TargetChoice.GradleChosen(task, listOf("--offline"), listOf("a")), choice)
    }

    @Test
    fun `refuses --task without --gradle`() {
        val choice = chooseTarget(noFlags.copy(task = "run", jar = Path.of("a.jar")), LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.Invalid(LaunchTargetText.needsGradle("--task", LAUNCH_FLAGS)), choice)
    }

    @Test
    fun `refuses --gradle-arg without --gradle`() {
        val choice = chooseTarget(noFlags.copy(gradleArgs = listOf("--offline")), LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.Invalid(LaunchTargetText.needsGradle("--gradle-arg", LAUNCH_FLAGS)), choice)
    }

    @Test
    fun `refuses a task list`() {
        val choice = chooseTarget(gradleFlags.copy(task = "run,runDemo"), LAUNCH_FLAGS, workingDirectory)

        val problem = (choice as TargetChoice.Invalid).problem
        assertTrue(problem.startsWith("--task"), "Problem: $problem")
    }

    @ParameterizedTest
    @ValueSource(strings = ["--jar", "--classpath", "--main", "a command after --", "--java"])
    fun `refuses --gradle with another target flag`(flag: String) {
        val choice = chooseTarget(gradleFlagsWith.getValue(flag), LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.Invalid(LaunchTargetText.notWithGradle(flag, LAUNCH_FLAGS)), choice)
    }

    @Test
    fun `chooses a bundle target for an app folder`(
        @TempDir temp: Path,
    ) {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")

        val flags = noFlags.copy(command = listOf(bundle.toString()), args = listOf("a"))

        val choice = chooseTarget(flags, LAUNCH_FLAGS, workingDirectory)

        val chosen = choice as TargetChoice.BundleChosen
        assertEquals(bundle, chosen.bundle.root)
        assertEquals(listOf("a"), chosen.appArgs)
    }

    @Test
    fun `finds a relative bundle path from the working directory`(
        @TempDir temp: Path,
    ) {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")

        val choice = chooseTarget(noFlags.copy(command = listOf(bundle.fileName.toString())), LAUNCH_FLAGS, temp)

        assertEquals(bundle, (choice as TargetChoice.BundleChosen).bundle.root)
    }

    @Test
    fun `chooses a bundle target for the path inside a bundle`(
        @TempDir temp: Path,
    ) {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val launcher = bundle.resolve("Contents/MacOS/$SAMPLE_BUNDLE_NAME")

        val choice = chooseTarget(noFlags.copy(command = listOf(launcher.toString())), LAUNCH_FLAGS, workingDirectory)

        assertEquals(bundle, (choice as TargetChoice.BundleChosen).bundle.root)
    }

    @Test
    fun `chooses a command target for a word that is not a valid path`() {
        val choice = chooseTarget(noFlags.copy(command = listOf("bad\u0000word")), LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.Chosen(LaunchTarget.Command(listOf("bad\u0000word"))), choice)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "/nonexistent/My.app",
            "/nonexistent/My.app/",
            "/nonexistent/My.app/Contents/MacOS/My",
            "C:\\Apps\\My.app\\Contents",
            "C:\\Apps\\MyApp\\MyApp.exe",
        ],
    )
    fun `refuses a packaged app path that does not exist`(word: String) {
        val choice = chooseTarget(noFlags.copy(command = listOf(word)), LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.Refused(BundleText.noApp(word)), choice)
    }

    @Test
    fun `chooses a command target for a program that does not exist`() {
        val choice = chooseTarget(noFlags.copy(command = listOf("/nonexistent/tool")), LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.Chosen(LaunchTarget.Command(listOf("/nonexistent/tool"))), choice)
    }

    @Test
    fun `chooses a command target for an exe that exists outside a packaged app`(
        @TempDir temp: Path,
    ) {
        val installer = Files.createFile(temp.resolve("Setup.exe")).toString()

        val choice = chooseTarget(noFlags.copy(command = listOf(installer)), LAUNCH_FLAGS, workingDirectory)

        assertEquals(TargetChoice.Chosen(LaunchTarget.Command(listOf(installer))), choice)
    }

    private val gradleFlagsWith =
        mapOf(
            "--jar" to gradleFlags.copy(jar = Path.of("a.jar")),
            "--classpath" to gradleFlags.copy(classpath = "lib/*"),
            "--main" to gradleFlags.copy(main = "com.example.MainKt"),
            "a command after --" to gradleFlags.copy(command = listOf("java")),
            "--java" to gradleFlags.copy(java = "/usr/bin/java"),
        )
}
