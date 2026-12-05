package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.attach.AttachableJvm

private const val CDB_MAIN_CLASS = "com.mitsinsar.cdb.cli.MainKt"
private val TOOL_COMMAND_PREFIXES =
    listOf(
        CDB_MAIN_CLASS,
        "org.gradle.",
        "worker.org.gradle.",
        "com.intellij.",
        "org.jetbrains.idea",
        "org.jetbrains.jps.",
        "org.jetbrains.kotlin.",
    )

internal data class AgentPresence(
    val ownPid: Long,
    val pidsWithPortFile: Set<Long>,
)

internal fun jvmsWithoutAgent(
    jvms: List<AttachableJvm>,
    presence: AgentPresence,
): List<AttachableJvm> =
    jvms.filter { jvm ->
        jvm.pid != presence.ownPid && jvm.pid !in presence.pidsWithPortFile && !isTool(jvm)
    }

private fun isTool(jvm: AttachableJvm): Boolean =
    TOOL_COMMAND_PREFIXES.any { prefix -> jvm.javaCommand.startsWith(prefix) }
