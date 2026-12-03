package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.environment.MAC_OS
import java.nio.file.Files
import java.nio.file.Path

internal const val SAMPLE_BUNDLE_NAME = "My App"
internal const val SAMPLE_MAIN_CLASS = "com.example.MainKt"

internal fun writeSampleBundle(
    directory: Path,
    appJavaVersion: String?,
    modules: String? = null,
): Path {
    val bundle = directory.resolve("$SAMPLE_BUNDLE_NAME.app")
    writeFile(bundle.resolve("Contents/MacOS/$SAMPLE_BUNDLE_NAME"), "")
    writeFile(bundle.resolve("Contents/app/$SAMPLE_BUNDLE_NAME.cfg"), sampleLaunchConfig())
    val runtimeHome = Files.createDirectories(bundle.resolve("Contents/runtime/Contents/Home"))
    appJavaVersion?.let { version -> writeFile(runtimeHome.resolve("release"), releaseText(version, modules)) }
    return bundle
}

internal fun writeSampleJdk(
    directory: Path,
    javaVersion: String,
): Path {
    val jdk = directory.resolve("jdk-$javaVersion")
    writeFile(jdk.resolve("release"), "JAVA_VERSION=\"$javaVersion\"\n")
    return writeFile(jdk.resolve("bin/java"), "")
}

private fun releaseText(
    javaVersion: String,
    modules: String?,
): String {
    val modulesLine = modules?.let { names -> "MODULES=\"$names\"\n" }.orEmpty()
    return "JAVA_VERSION=\"$javaVersion\"\n$modulesLine"
}

private fun sampleLaunchConfig(): String =
    """
    [Application]
    app.classpath=${'$'}APPDIR/app.jar
    app.mainclass=$SAMPLE_MAIN_CLASS

    [JavaOptions]
    java-options=-Dskiko.library.path=${'$'}APPDIR
    """.trimIndent()

private fun writeFile(
    path: Path,
    text: String,
): Path {
    Files.createDirectories(path.parent)
    return Files.writeString(path, text)
}

internal fun sampleBundleContext(directory: Path): LaunchContext =
    LaunchContext(
        variables = emptyMap(),
        bundledAgent = directory.resolve("cdb-agent.jar"),
        bundledPlugin = null,
        launchId = "launch-1",
        cdbHome = directory.resolve("home"),
        workingDirectory = directory,
        osName = MAC_OS,
    )

internal fun sampleBundleRequest(
    bundle: Path,
    java: String?,
): RequestedLaunch =
    RequestedLaunch(
        target =
            TargetFlags(
                jar = null,
                classpath = null,
                main = null,
                args = emptyList(),
                java = java,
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
