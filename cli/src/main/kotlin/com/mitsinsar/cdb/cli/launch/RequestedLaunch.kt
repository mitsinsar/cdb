package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import java.nio.file.Path

internal data class RequestedLaunch(
    val target: TargetFlags,
    val jvmArgs: List<String>,
    val env: Map<String, String>,
    val unsetEnv: List<String>,
    val cwd: Path?,
    val name: String?,
    val dataDir: Path?,
    val agent: Path?,
    val inject: Inject?,
    val environment: EnvironmentSettings,
    val isCopied: Boolean = false,
    val isOwnRuntime: Boolean = false,
)
