package com.mitsinsar.cdb.integration

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

private const val ROOT_DIRECTORY_PROPERTY = "cdb.rootDirectory"
private const val PLUGIN_JAR_PROPERTY = "cdb.pluginJar"
private const val PROJECT_NAME = "gradle-launch"
private const val WRAPPER_FOLDER = "gradle/wrapper"
private const val APPLICATION_PLUGIN = "application"
private const val CDB_PLUGIN = GRADLE_PLUGIN_ID
private val WRAPPER_SCRIPTS = listOf("gradlew", "gradlew.bat")
const val NEWEST_SAMPLE_FOLDER = "sample-apps/newest"
const val RELEASE_TASK_NAME = "runRelease"
const val HOT_RELOAD_TASK_NAME = "runHot"
const val UNLISTED_TASK_NAME = "runDemo"

val repositoryRoot: Path
    get() = Path.of(checkNotNull(System.getProperty(ROOT_DIRECTORY_PROPERTY)) { "$ROOT_DIRECTORY_PROPERTY is not set" })

object GradleLaunchBuild {
    fun writeApplication(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        writeProject(directory, applicationScript(sample, listOf(APPLICATION_PLUGIN)))
    }

    fun writeApplicationThenCdb(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        writeProject(directory, cdbBuildscript() + applicationScript(sample, listOf(APPLICATION_PLUGIN, CDB_PLUGIN)))
    }

    fun writeCdbThenApplication(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        writeProject(directory, cdbBuildscript() + applicationScript(sample, listOf(CDB_PLUGIN, APPLICATION_PLUGIN)))
    }

    fun writeWithBuildSrc(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        writeApplication(directory, sample)
        val buildSrc = Files.createDirectories(directory.resolve("buildSrc"))
        Files.writeString(buildSrc.resolve("settings.gradle"), "")
        Files.writeString(buildSrc.resolve("build.gradle"), "")
    }

    fun writeUnlistedTask(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        val listing = "cdb {\n    taskNames = ['run']\n}\n"
        val script = applicationScript(sample, listOf(APPLICATION_PLUGIN, CDB_PLUGIN)) + listing
        writeProject(directory, cdbBuildscript() + script + javaExecTask(UNLISTED_TASK_NAME, sample))
    }

    fun writeReleaseTask(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        writeProject(directory, javaExecTask(RELEASE_TASK_NAME, sample))
    }

    fun writeTaskThatIsNotJavaExec(directory: Path) {
        writeProject(directory, "tasks.register('$HOT_RELOAD_TASK_NAME')\n")
    }

    fun writeSourceThatDoesNotCompile(directory: Path) {
        val script = "apply plugin: ${groovyQuoted(APPLICATION_PLUGIN)}\napplication {\n    mainClass = 'Broken'\n}\n"
        writeProject(directory, script)
        val sourceFolder = Files.createDirectories(directory.resolve("src/main/java"))
        Files.writeString(sourceFolder.resolve("Broken.java"), "public class Broken { not java }\n")
    }

    private fun writeProject(
        directory: Path,
        script: String,
    ) {
        Files.writeString(directory.resolve("settings.gradle"), "rootProject.name = '$PROJECT_NAME'\n")
        Files.writeString(directory.resolve("build.gradle"), script)
        copyWrapper(directory)
    }

    private fun copyWrapper(directory: Path) {
        WRAPPER_SCRIPTS.forEach { script ->
            Files.copy(repositoryRoot.resolve(script), directory.resolve(script), StandardCopyOption.COPY_ATTRIBUTES)
        }
        val wrapperFolder = Files.createDirectories(directory.resolve(WRAPPER_FOLDER))
        Files.list(repositoryRoot.resolve(WRAPPER_FOLDER)).use { files ->
            files.forEach { file -> Files.copy(file, wrapperFolder.resolve(file.fileName)) }
        }
    }

    private fun cdbBuildscript(): String {
        val pluginJar = checkNotNull(System.getProperty(PLUGIN_JAR_PROPERTY)) { "$PLUGIN_JAR_PROPERTY is not set" }
        return "buildscript {\n    dependencies { classpath files(${groovyQuoted(pluginJar)}) }\n}\n"
    }

    private fun applicationScript(
        sample: SampleAppBuild,
        pluginIds: List<String>,
    ): String {
        val applied = pluginIds.joinToString("") { pluginId -> "apply plugin: ${groovyQuoted(pluginId)}\n" }
        return applied +
            """
            dependencies {
                implementation files(${sampleJars(sample)})
            }
            application {
                mainClass = '$SAMPLE_MAIN_CLASS'
            }
            """.trimIndent() + "\n"
    }

    private fun javaExecTask(
        taskName: String,
        sample: SampleAppBuild,
    ): String =
        """
        tasks.register('$taskName', JavaExec) {
            classpath = files(${sampleJars(sample)})
            mainClass = '$SAMPLE_MAIN_CLASS'
        }
        """.trimIndent() + "\n"

    private fun sampleJars(sample: SampleAppBuild): String =
        sample.classpath.split(File.pathSeparator).joinToString(", ") { jar -> groovyQuoted(jar) }
}
