package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.environment.MAC_OS
import com.mitsinsar.cdb.cli.launch.bundle.BundleCopyText
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class BundleLaunchSpecTest {
    @TempDir
    lateinit var temp: Path

    @Test
    fun `names the app after the bundle`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val java = writeSampleJdk(temp, javaVersion = "21")

        val choice = chooseLaunchSpec(requestedFor(bundle, java), context, LAUNCH_FLAGS)

        assertEquals(SAMPLE_BUNDLE_NAME, (choice as SpecChoice.Built).spec.options.name)
    }

    @Test
    fun `refuses a jdk older than the app's java`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21.0.2")
        val java = writeSampleJdk(temp, javaVersion = "17.0.9")

        val choice = chooseLaunchSpec(requestedFor(bundle, java), context, LAUNCH_FLAGS)

        val expected = "$SAMPLE_BUNDLE_NAME was built for Java 21; $java is Java 17. Give a newer JDK with --java."
        assertEquals(SpecChoice.Refused(expected), choice)
    }

    @Test
    fun `warns and goes ahead without a runtime release`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = null)
        val java = writeSampleJdk(temp, javaVersion = "21")

        val choice = chooseLaunchSpec(requestedFor(bundle, java), context, LAUNCH_FLAGS)

        assertEquals(listOf(BundleText.unknownAppJava(SAMPLE_BUNDLE_NAME)), (choice as SpecChoice.Built).warnings)
    }

    @Test
    fun `says how to check the jdk when its version cannot be read`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val java = Files.createFile(temp.resolve("java"))

        val choice = chooseLaunchSpec(requestedFor(bundle, java), context, LAUNCH_FLAGS)

        val warning = (choice as SpecChoice.Built).warnings.single()
        assertTrue(warning.endsWith("Give the JDK with --java or set JAVA_HOME to check it."), warning)
    }

    @Test
    fun `runs a copied bundle from the copy`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val java = writeSampleJdk(temp, javaVersion = "21")
        val requested = requestedFor(bundle, java).copy(isCopied = true)

        val spec = (chooseLaunchSpec(requested, context, LAUNCH_FLAGS) as SpecChoice.Built).spec

        val copyFolder = temp.resolve("home/copies/launch-1")
        val command = bundleJdkCommand(spec.target as LaunchTarget.Bundle, spec.options)
        assertTrue(command.contains("-cp") && command.contains("$copyFolder/app.jar"), command.toString())
        assertTrue(command.contains("-Dskiko.library.path=$copyFolder"), command.toString())
    }

    @Test
    fun `refuses --copy without a bundle`() {
        val requested = requestedFor(temp.resolve("app.jar"), temp.resolve("java")).copy(isCopied = true)
        val jarFlags = requested.target.copy(command = emptyList(), jar = temp.resolve("app.jar"))

        val choice = chooseLaunchSpec(requested.copy(target = jarFlags), context, LAUNCH_FLAGS)

        assertEquals(SpecChoice.Invalid(BundleCopyText.needsBundle("--copy")), choice)
    }

    private val context: LaunchContext
        get() =
            LaunchContext(
                variables = emptyMap(),
                bundledAgent = temp.resolve("cdb-agent.jar"),
                bundledPlugin = null,
                launchId = "launch-1",
                cdbHome = temp.resolve("home"),
                workingDirectory = temp,
                osName = MAC_OS,
            )

    private fun requestedFor(
        bundle: Path,
        java: Path,
    ): RequestedLaunch =
        RequestedLaunch(
            target =
                TargetFlags(
                    jar = null,
                    classpath = null,
                    main = null,
                    args = emptyList(),
                    java = java.toString(),
                    command = listOf(bundle.toString()),
                    isGradle = false,
                    task = null,
                    gradleArgs = emptyList(),
                ),
            jvmArgs = emptyList(),
            env = emptyMap(),
            unsetEnv = emptyList(),
            cwd = null,
            name = null,
            dataDir = null,
            agent = null,
            inject = null,
            environment = EnvironmentSettings.NONE,
        )
}
