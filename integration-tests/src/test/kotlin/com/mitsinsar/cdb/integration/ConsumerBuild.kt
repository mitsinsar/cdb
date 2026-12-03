package com.mitsinsar.cdb.integration

import java.nio.file.Files
import java.nio.file.Path

private const val CONSUMER_PROJECT_NAME = "consumer"
const val HOOKS_APP_MAIN_CLASS = "HooksApp"
const val HOOKS_APP_STATE = "counter"
const val HOOKS_APP_OUTPUT_PREFIX = "registered: "

data class StagedCoordinates(
    val repository: Path,
    val version: String,
)

object ConsumerBuild {
    fun writeKotlinClientProject(
        directory: Path,
        kotlinVersion: String,
        staged: StagedCoordinates,
    ) {
        val script =
            """
            buildscript {
                repositories {
                    gradlePluginPortal()
                    mavenCentral()
                }
                dependencies {
                    classpath 'org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlinVersion'
                }
            }
            apply plugin: 'org.jetbrains.kotlin.jvm'
            ${repositoriesBlock(staged)}
            dependencies {
                implementation '$PUBLISHED_GROUP:cdb-client:${staged.version}'
            }
            """.trimIndent()
        writeProject(directory, script)
        writeSource(directory, "src/main/kotlin/Use.kt", kotlinClientSource())
    }

    fun writeJavaHooksApp(
        directory: Path,
        staged: StagedCoordinates,
    ) {
        val script =
            """
            plugins {
                id 'application'
            }
            ${repositoriesBlock(staged)}
            dependencies {
                implementation '$PUBLISHED_GROUP:cdb-hooks:${staged.version}'
            }
            application {
                mainClass = '$HOOKS_APP_MAIN_CLASS'
            }
            """.trimIndent()
        writeProject(directory, script)
        writeSource(directory, "src/main/java/$HOOKS_APP_MAIN_CLASS.java", javaHooksSource())
    }

    private fun repositoriesBlock(staged: StagedCoordinates): String =
        """
        repositories {
            maven { url = uri('${staged.repository.toUri()}') }
            mavenCentral()
        }
        """.trimIndent()

    private fun kotlinClientSource(): String =
        """
        import com.mitsinsar.cdb.client.Cdb
        import com.mitsinsar.cdb.client.tap

        fun tapIncrement() {
            Cdb.connect("Demo").tap("Increment")
        }
        """.trimIndent()

    private fun javaHooksSource(): String =
        """
        import com.mitsinsar.cdb.hooks.AgentBridge;
        import com.mitsinsar.cdb.hooks.CdbHooks;

        public class $HOOKS_APP_MAIN_CLASS {
            public static void main(String[] arguments) {
                CdbHooks.state("$HOOKS_APP_STATE", () -> 1);
                System.out.println("$HOOKS_APP_OUTPUT_PREFIX" + AgentBridge.states().keySet());
            }
        }
        """.trimIndent()

    private fun writeProject(
        directory: Path,
        script: String,
    ) {
        Files.writeString(directory.resolve("settings.gradle"), "rootProject.name = '$CONSUMER_PROJECT_NAME'\n")
        Files.writeString(directory.resolve("build.gradle"), script + "\n")
    }

    private fun writeSource(
        directory: Path,
        relativePath: String,
        source: String,
    ) {
        val file = directory.resolve(relativePath)
        Files.createDirectories(file.parent)
        Files.writeString(file, source + "\n")
    }
}
