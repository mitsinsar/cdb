package com.mitsinsar.cdb.cli.attach

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.path
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.duration.durationOption

internal const val DEFAULT_ATTACH_TIMEOUT_MS = 15_000L

internal class AttachFlags : OptionGroup() {
    val name by option("--name", help = AttachText.NAME_HELP)
    val agent by option("--agent", help = AttachText.AGENT_HELP).path(mustExist = true, canBeDir = false)
    val timeoutMs by durationOption(
        "--timeout",
        AttachText.timeoutHelp(DEFAULT_ATTACH_TIMEOUT_MS, DurationText.CLI_FORMAT),
        DEFAULT_ATTACH_TIMEOUT_MS,
    )

    fun requested(query: String?): RequestedAttach = RequestedAttach(query, name, agent, timeoutMs)
}
