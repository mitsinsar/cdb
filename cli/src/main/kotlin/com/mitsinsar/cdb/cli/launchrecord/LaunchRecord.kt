package com.mitsinsar.cdb.cli.launchrecord

internal data class LaunchRecord(
    val launchId: String,
    val name: String,
    val pid: Long,
    val startedAt: String,
    val workingDirectory: String,
    val logFile: String?,
    val launch: RecordedArguments,
)

internal data class RecordedArguments(
    val jar: String?,
    val classpath: String?,
    val main: String?,
    val args: List<String>,
    val java: String?,
    val command: List<String>,
    val jvmArgs: List<String>,
    val envKeys: List<String>,
    val unsetEnv: List<String>,
    val cwd: String?,
    val givenName: String?,
    val dataDir: String?,
    val agent: String?,
    val inject: String?,
    val until: String,
    val log: String?,
    val locale: String?,
    val timeZone: String?,
    val scale: String?,
    val gradle: Boolean,
    val task: String?,
    val gradleArgs: List<String>,
    val bundle: String?,
    val ownRuntime: Boolean,
    val copy: Boolean,
)
