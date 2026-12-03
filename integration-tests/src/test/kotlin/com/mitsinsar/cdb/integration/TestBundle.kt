package com.mitsinsar.cdb.integration

import java.io.File
import java.nio.file.Files
import java.nio.file.Path

const val TEST_BUNDLE_NAME = "My Sample"
private const val APP_VERSION_OPTION = "-Djpackage.app-version=1.0.0"
private val runningJavaVersion: String = System.getProperty("java.version")

object TestBundle {
    fun write(
        directory: Path,
        sample: SampleAppBuild,
    ): Path = writeForJava(directory, sample, runningJavaVersion)

    fun writeForJava(
        directory: Path,
        sample: SampleAppBuild,
        javaVersion: String,
    ): Path = writeWithRelease(directory, sample, "JAVA_VERSION=\"$javaVersion\"\n")

    fun writeWithModules(
        directory: Path,
        sample: SampleAppBuild,
        modules: String,
    ): Path = writeWithRelease(directory, sample, "JAVA_VERSION=\"$runningJavaVersion\"\nMODULES=\"$modules\"\n")

    private fun writeWithRelease(
        directory: Path,
        sample: SampleAppBuild,
        release: String,
    ): Path {
        val bundle = directory.resolve("$TEST_BUNDLE_NAME.app")
        val contents = bundle.resolve("Contents")
        val jarNames = copyJars(sample, Files.createDirectories(contents.resolve("app")))
        Files.writeString(contents.resolve("app").resolve("$TEST_BUNDLE_NAME.cfg"), launchConfig(jarNames))
        Files.createFile(Files.createDirectories(contents.resolve("MacOS")).resolve(TEST_BUNDLE_NAME))
        val runtimeHome = Files.createDirectories(contents.resolve("runtime/Contents/Home"))
        Files.writeString(runtimeHome.resolve("release"), release)
        return bundle
    }

    private fun copyJars(
        sample: SampleAppBuild,
        appFolder: Path,
    ): List<String> =
        sample.classpath.split(File.pathSeparator).map { entry ->
            val jar = Path.of(entry)
            Files.copy(jar, appFolder.resolve(jar.fileName))
            jar.fileName.toString()
        }

    private fun launchConfig(jarNames: List<String>): String {
        val classpathLines = jarNames.map { jarName -> "app.classpath=\$APPDIR/$jarName" }
        val javaOptionLines = (hiddenSampleJvmArguments + APP_VERSION_OPTION).map { option -> "java-options=$option" }
        val lines =
            listOf("[Application]") + classpathLines + "app.mainclass=$SAMPLE_MAIN_CLASS" +
                listOf("", "[JavaOptions]") + javaOptionLines
        return lines.joinToString("\n", postfix = "\n")
    }
}
