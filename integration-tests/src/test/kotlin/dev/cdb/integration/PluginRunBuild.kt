package dev.cdb.integration

import java.io.File
import java.nio.file.Files
import java.nio.file.Path

private const val PLUGIN_RUN_PROJECT_NAME = "plugin-run"
const val DEMO_TASK_NAME = "runDemo"

object PluginRunBuild {
    fun write(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        writeProject(directory, buildScript(sample))
    }

    fun writeWithListedDemoTask(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        writeProject(directory, buildScript(sample) + "\n" + listedDemoTaskScript())
    }

    private fun writeProject(
        directory: Path,
        script: String,
    ) {
        Files.writeString(directory.resolve("settings.gradle"), "rootProject.name = '$PLUGIN_RUN_PROJECT_NAME'\n")
        Files.writeString(directory.resolve("gradle.properties"), "org.gradle.daemon=false\n")
        Files.writeString(directory.resolve("build.gradle"), script)
    }

    private fun listedDemoTaskScript(): String {
        val jvmArguments = hiddenSampleJvmArguments.joinToString(", ") { argument -> quoted(argument) }
        return """
            cdb {
                taskNames = ['run', '$DEMO_TASK_NAME']
            }
            tasks.register('$DEMO_TASK_NAME', JavaExec) {
                classpath = sourceSets.main.runtimeClasspath
                mainClass = '$SAMPLE_MAIN_CLASS'
                jvmArgs($jvmArguments)
            }
            """.trimIndent()
    }

    private fun buildScript(sample: SampleAppBuild): String {
        val jars = sample.classpath.split(File.pathSeparator).joinToString(", ") { jar -> quoted(jar) }
        val jvmArguments = hiddenSampleJvmArguments.joinToString(", ") { argument -> quoted(argument) }
        return """
            plugins {
                id 'application'
                id 'io.github.mitsinsar.cdb'
            }
            dependencies {
                implementation files($jars)
            }
            application {
                mainClass = '$SAMPLE_MAIN_CLASS'
            }
            tasks.named('run') {
                jvmArgs($jvmArguments)
            }
            """.trimIndent()
    }

    private fun quoted(text: String): String = "'" + text.replace("\\", "\\\\").replace("'", "\\'") + "'"
}
