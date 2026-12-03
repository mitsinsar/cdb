package com.mitsinsar.cdb.mcp.tools.cdb

enum class LaunchUntil(
    val wireName: String,
) {
    AGENT("agent"),
    WINDOW("window"),
}

data class LaunchRequest(
    val jar: String? = null,
    val classpath: String? = null,
    val main: String? = null,
    val command: List<String> = emptyList(),
    val bundle: String? = null,
    val args: List<String> = emptyList(),
    val gradle: Boolean = false,
    val task: String? = null,
    val gradleArgs: List<String> = emptyList(),
    val jvmArgs: List<String> = emptyList(),
    val env: Map<String, String> = emptyMap(),
    val cwd: String? = null,
    val name: String? = null,
    val dataDir: String? = null,
    val until: LaunchUntil? = null,
    val timeoutMs: Long? = null,
    val keepOnFailure: Boolean = false,
    val ownRuntime: Boolean = false,
    val copy: Boolean = false,
    val locale: String? = null,
    val timeZone: String? = null,
    val scale: ScaleSetting? = null,
)
