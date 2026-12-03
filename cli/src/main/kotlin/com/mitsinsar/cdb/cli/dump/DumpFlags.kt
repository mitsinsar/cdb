package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.cli.CliText

internal data class DumpFlags(
    val isCompact: Boolean,
    val isJson: Boolean,
    val compact: CompactOptions,
)

internal fun usageProblemOf(flags: DumpFlags): String? =
    when {
        flags.isCompact && flags.isJson -> CliText.COMPACT_WITH_JSON
        flags.compact.maxDepth != null && flags.isJson -> CliText.MAX_DEPTH_WITH_JSON
        flags.compact.maxDepth != null && !flags.isCompact -> CliText.MAX_DEPTH_NEEDS_COMPACT
        flags.compact.filter != null && !flags.isCompact && !flags.isJson -> CliText.FILTER_NEEDS_COMPACT_OR_JSON
        else -> null
    }
