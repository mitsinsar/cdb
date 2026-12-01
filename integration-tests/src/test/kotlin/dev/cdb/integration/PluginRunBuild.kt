package dev.cdb.integration

import java.io.File
import java.nio.file.Files
import java.nio.file.Path

private const val PLUGIN_RUN_PROJECT_NAME = "plugin-run"

object PluginRunBuild {
    fun write(
        directory: Path,
        sample: SampleAppBuild,
    ) {
        Files.writeString(directory.resolve("settings.gradle"), "rootProject.name = '$PLUGIN_RUN_PROJECT_NAME'\n")
        Files.writeString(directory.resolve("gradle.properties"), "org.gradle.daemon=false\n")
        Files.writeString(directory.resolve("build.gradle"), buildScript(sample))
    }

    private fun buildScript(sample: SampleAppBuild): String {
        val jars = sample.classpath.split(File.pathSeparator).joinToString(", ") { jar -> quoted(jar) }
        val jvmArguments = hiddenSampleJvmArguments.joinToString(", ") { argument -> quoted(argument) }
        return """
            plugins {
                id 'application'
                id 'dev.cdb'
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
