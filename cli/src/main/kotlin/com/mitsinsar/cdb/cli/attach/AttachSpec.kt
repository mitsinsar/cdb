package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.launch.LaunchText
import com.mitsinsar.cdb.protocol.discovery.AgentArguments
import com.mitsinsar.cdb.protocol.discovery.AgentArgumentsCodec
import java.nio.file.Path

private const val OPTIONS_SEPARATOR = '='

internal data class RequestedAttach(
    val query: String?,
    val name: String?,
    val agent: Path?,
    val timeoutMs: Long,
)

internal data class AttachSpec(
    val query: String,
    val agentJar: Path,
    val options: String,
    val timeoutMs: Long,
)

internal sealed interface AttachSpecChoice {
    data class Built(
        val spec: AttachSpec,
    ) : AttachSpecChoice

    data class Invalid(
        val problem: String,
    ) : AttachSpecChoice
}

internal fun chooseAttachSpec(
    requested: RequestedAttach,
    bundledAgent: Path?,
    cdbHome: Path,
): AttachSpecChoice {
    val query = requested.query ?: return AttachSpecChoice.Invalid(AttachTargetText.NO_APP)
    val agentJar = (requested.agent ?: bundledAgent)?.toAbsolutePath()
    if (agentJar == null) return AttachSpecChoice.Invalid(LaunchText.NO_AGENT)
    if (OPTIONS_SEPARATOR in agentJar.toString()) {
        return AttachSpecChoice.Invalid(AttachText.agentPathHasEquals(agentJar.toString()))
    }
    val options = AgentArgumentsCodec.encode(AgentArguments(cdbHome.toAbsolutePath().toString(), requested.name))
    val bytes = attachArgumentBytes(agentJar.toString(), options)
    if (bytes > ATTACH_ARGUMENT_MAX_BYTES) return AttachSpecChoice.Invalid(AttachText.argumentsTooLong(bytes))
    return AttachSpecChoice.Built(AttachSpec(query, agentJar, options, requested.timeoutMs))
}
