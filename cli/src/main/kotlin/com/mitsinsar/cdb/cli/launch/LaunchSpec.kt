package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.launch.bundle.AppBundle
import com.mitsinsar.cdb.cli.launch.bundle.BundleCopy
import com.mitsinsar.cdb.cli.launch.bundle.LaunchConfig
import com.mitsinsar.cdb.cli.launch.bundle.RuntimeRelease
import com.mitsinsar.cdb.cli.launch.gradle.GradleTask
import java.nio.file.Path

internal data class LaunchSpec(
    val target: LaunchTarget,
    val options: LaunchOptions,
)

internal sealed interface LaunchTarget {
    data class Jar(
        val path: Path,
        val args: List<String>,
    ) : LaunchTarget

    data class MainClass(
        val classpath: String,
        val main: String,
        val args: List<String>,
    ) : LaunchTarget

    data class Command(
        val words: List<String>,
    ) : LaunchTarget

    data class Gradle(
        val wrapper: Path,
        val pluginJar: Path,
        val projectFolder: Path,
        val task: GradleTask,
        val gradleArgs: List<String>,
        val appArgs: List<String>,
    ) : LaunchTarget

    data class Bundle(
        val bundle: AppBundle,
        val config: LaunchConfig,
        val runtime: RuntimeRelease?,
        val mode: BundleMode,
        val appArgs: List<String>,
        val copy: BundleCopy?,
    ) : LaunchTarget
}

internal enum class BundleMode { JDK, OWN_RUNTIME }

internal enum class Inject { JAVAAGENT, ENV }

internal data class LaunchOptions(
    val java: String,
    val jvmArgs: List<String>,
    val env: Map<String, String>,
    val unsetEnv: List<String>,
    val existingJavaOptions: String?,
    val cwd: Path?,
    val name: String?,
    val dataDir: Path?,
    val agentJar: Path?,
    val inject: Inject?,
    val launchId: String,
    val cdbHome: Path,
    val environment: EnvironmentSettings,
)
