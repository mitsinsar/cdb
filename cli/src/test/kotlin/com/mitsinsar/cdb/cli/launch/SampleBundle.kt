package com.mitsinsar.cdb.cli.launch

import java.nio.file.Files
import java.nio.file.Path

internal const val SAMPLE_BUNDLE_NAME = "My App"
internal const val SAMPLE_MAIN_CLASS = "com.example.MainKt"

internal fun writeSampleBundle(
    directory: Path,
    appJavaVersion: String?,
): Path {
    val bundle = directory.resolve("$SAMPLE_BUNDLE_NAME.app")
    writeFile(bundle.resolve("Contents/MacOS/$SAMPLE_BUNDLE_NAME"), "")
    writeFile(bundle.resolve("Contents/app/$SAMPLE_BUNDLE_NAME.cfg"), sampleLaunchConfig())
    val runtimeHome = Files.createDirectories(bundle.resolve("Contents/runtime/Contents/Home"))
    appJavaVersion?.let { version -> writeFile(runtimeHome.resolve("release"), "JAVA_VERSION=\"$version\"\n") }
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
