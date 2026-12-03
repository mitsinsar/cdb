package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.launch.bundle.OwnRuntimeText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

private const val INSTRUMENT_MODULES = "java.base java.desktop java.instrument"
private const val NO_INSTRUMENT_MODULES = "java.base java.desktop"

class OwnRuntimeLaunchSpecTest {
    @TempDir
    lateinit var temp: Path

    @ParameterizedTest
    @ValueSource(
        strings = ["--java", "--copy", "--jvm-arg", "--data-dir", "--inject", "--locale", "--time-zone", "--scale"],
    )
    fun `refuses --jvm-arg with --own-runtime`(flag: String) {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21", INSTRUMENT_MODULES)
        val requested = withFlag(flag, ownRuntimeRequest(bundle))

        val choice = chooseLaunchSpec(requested, sampleBundleContext(temp), LAUNCH_FLAGS)

        assertEquals(SpecChoice.Invalid(OwnRuntimeText.notWithOwnRuntime(flag, "--own-runtime")), choice)
    }

    @Test
    fun `refuses a runtime without java instrument`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21", NO_INSTRUMENT_MODULES)

        val choice = chooseLaunchSpec(ownRuntimeRequest(bundle), sampleBundleContext(temp), LAUNCH_FLAGS)

        val expected =
            "$SAMPLE_BUNDLE_NAME's runtime has no java.instrument, so the agent cannot load into it. " +
                "Run it on a full JDK: drop --own-runtime."
        assertEquals(SpecChoice.Refused(expected), choice)
    }

    @Test
    fun `goes ahead when the runtime does not list its modules`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21", modules = null)

        val choice = chooseLaunchSpec(ownRuntimeRequest(bundle), sampleBundleContext(temp), LAUNCH_FLAGS)

        assertEquals(BundleMode.OWN_RUNTIME, ((choice as SpecChoice.Built).spec.target as LaunchTarget.Bundle).mode)
    }

    @Test
    fun `passes only --arg values to the launcher`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21", INSTRUMENT_MODULES)
        val requested = withArgs(ownRuntimeRequest(bundle), listOf("--flag"))

        val spec = (chooseLaunchSpec(requested, sampleBundleContext(temp), LAUNCH_FLAGS) as SpecChoice.Built).spec

        val launcher = bundle.resolve("Contents/MacOS/$SAMPLE_BUNDLE_NAME").toString()
        assertEquals(listOf(launcher, "--flag"), buildProcess(spec).command)
    }

    @Test
    fun `passes environment changes to the launcher`() {
        val bundle = writeSampleBundle(temp, appJavaVersion = "21", INSTRUMENT_MODULES)
        val requested = ownRuntimeRequest(bundle).copy(env = mapOf("MODE" to "demo"), unsetEnv = listOf("HOME"))

        val spec = (chooseLaunchSpec(requested, sampleBundleContext(temp), LAUNCH_FLAGS) as SpecChoice.Built).spec

        assertEquals(mapOf("MODE" to "demo", "HOME" to null), buildProcess(spec).environment)
    }

    @Test
    fun `refuses --own-runtime without a bundle`() {
        val jar = temp.resolve("app.jar")
        val request = ownRuntimeRequest(jar)
        val jarFlags = request.target.copy(command = emptyList(), jar = jar)

        val choice = chooseLaunchSpec(request.copy(target = jarFlags), sampleBundleContext(temp), LAUNCH_FLAGS)

        assertTrue(choice is SpecChoice.Invalid && choice.problem.contains("--own-runtime"), choice.toString())
    }

    private fun ownRuntimeRequest(bundle: Path): RequestedLaunch =
        sampleBundleRequest(bundle, java = null).copy(isOwnRuntime = true)

    private fun withArgs(
        request: RequestedLaunch,
        args: List<String>,
    ): RequestedLaunch = request.copy(target = request.target.copy(args = args))

    private fun withFlag(
        flag: String,
        request: RequestedLaunch,
    ): RequestedLaunch =
        when (flag) {
            "--java" -> request.copy(target = request.target.copy(java = "/opt/jdk/bin/java"))
            "--copy" -> request.copy(isCopied = true)
            "--jvm-arg" -> request.copy(jvmArgs = listOf("-Xmx2g"))
            "--data-dir" -> request.copy(dataDir = Path.of("/data"))
            "--inject" -> request.copy(inject = Inject.ENV)
            "--locale" -> request.copy(environment = EnvironmentSettings.NONE.copy(locale = "de-DE"))
            "--time-zone" -> request.copy(environment = EnvironmentSettings.NONE.copy(timeZone = "UTC"))
            else -> request.copy(environment = EnvironmentSettings.NONE.copy(scale = "2"))
        }
}
