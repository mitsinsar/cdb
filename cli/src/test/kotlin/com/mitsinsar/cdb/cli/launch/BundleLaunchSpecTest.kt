package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.BundleCopyText
import com.mitsinsar.cdb.cli.launch.bundle.BundleJavaVersions
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.bundle.JavaSetting
import com.mitsinsar.cdb.cli.mcp.LAUNCH_PARAMETERS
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
    fun `names no flag for the jdk when the caller has none`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21.0.2")
        val java = writeSampleJdk(temp, javaVersion = "17.0.9")

        val choice = chooseLaunchSpec(requestedFor(bundle, java), context, LAUNCH_PARAMETERS)

        val problem = (choice as SpecChoice.Refused).problem
        assertEquals(BundleText.jdkTooOld(tooOldVersions(java), JavaSetting.Environment("\"env\"")), problem)
        assertTrue(problem.endsWith("Pass JAVA_HOME of a newer JDK in \"env\"."), problem)
    }

    @Test
    fun `checks the java found on the PATH given for the app`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21.0.2")
        val java = writeSampleJdk(temp, javaVersion = "17.0.9")
        val requested = sampleBundleRequest(bundle, java = null).copy(env = mapOf("PATH" to "${java.parent}"))

        val choice = chooseLaunchSpec(requested, context, LAUNCH_FLAGS)

        val versions = BundleJavaVersions(SAMPLE_BUNDLE_NAME, 21, "java", 17)
        val expected = BundleText.jdkTooOld(versions, JavaSetting.Flag("--java"))
        assertEquals(SpecChoice.Refused(expected), choice)
    }

    @Test
    fun `says to set JAVA_HOME when the jdk cannot be read and the caller has no flag`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val java = Files.createFile(temp.resolve("java"))

        val choice = chooseLaunchSpec(requestedFor(bundle, java), context, LAUNCH_PARAMETERS)

        val warning = (choice as SpecChoice.Built).warnings.single()
        assertTrue(warning.endsWith("Pass JAVA_HOME of the JDK in \"env\" to check it."), warning)
    }

    @Test
    fun `refuses a bundle given with a jar and names the jar parameter`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val flags = requestedFor(bundle, temp.resolve("java")).target.copy(jar = temp.resolve("app.jar"))
        val requested = requestedFor(bundle, temp.resolve("java")).copy(target = flags)

        val choice = chooseLaunchSpec(requested, context, LAUNCH_PARAMETERS)

        assertEquals(SpecChoice.Invalid(BundleText.notWithBundle("\"jar\"")), choice)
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

    private fun tooOldVersions(java: Path) = BundleJavaVersions(SAMPLE_BUNDLE_NAME, 21, java.toString(), 17)

    private val context: LaunchContext
        get() = sampleBundleContext(temp)

    private fun requestedFor(
        bundle: Path,
        java: Path,
    ): RequestedLaunch = sampleBundleRequest(bundle, java.toString())
}
