package com.mitsinsar.cdb.cli.attach

internal const val ATTACH_ARGUMENT_MAX_BYTES = 1_024

internal fun attachArgumentBytes(
    agentJar: String,
    options: String,
): Int = "$agentJar=$options".toByteArray(Charsets.UTF_8).size
