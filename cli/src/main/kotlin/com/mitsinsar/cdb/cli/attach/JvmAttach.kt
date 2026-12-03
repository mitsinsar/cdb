package com.mitsinsar.cdb.cli.attach

import java.nio.file.Path

internal data class AgentLoad(
    val pid: Long,
    val agentJar: Path,
    val options: String,
    val agentJavaRelease: Int?,
)

internal sealed interface LoadOutcome {
    data object Loaded : LoadOutcome

    data class TargetTooOld(
        val targetJavaVersion: Int,
        val agentJavaRelease: Int,
    ) : LoadOutcome

    data class Refused(
        val refusal: AttachRefusal,
    ) : LoadOutcome

    data object AttachUnavailable : LoadOutcome
}

internal interface JvmAttach {
    fun listJvms(): JvmListing

    fun loadAgent(load: AgentLoad): LoadOutcome
}

private const val ATTACH_MODULE = "jdk.attach"

internal fun jvmAttachForThisRuntime(): JvmAttach {
    if (ModuleLayer.boot().findModule(ATTACH_MODULE).isEmpty) return MissingJdkAttach
    return JdkAttach()
}
