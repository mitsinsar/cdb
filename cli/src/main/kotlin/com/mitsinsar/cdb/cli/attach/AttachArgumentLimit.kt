package com.mitsinsar.cdb.cli.attach

internal const val ATTACH_ARGUMENT_MAX_BYTES = 1_024
private const val OPTIONS_SEPARATOR = '='

internal fun attachArgumentBytes(
    agentJar: String,
    options: String,
): Int = "$agentJar=$options".toByteArray(Charsets.UTF_8).size

internal fun attachArgumentsProblem(
    agentJar: String,
    options: String,
): String? {
    if (OPTIONS_SEPARATOR in agentJar) return AttachText.agentPathHasEquals(agentJar)
    val bytes = attachArgumentBytes(agentJar, options)
    if (bytes > ATTACH_ARGUMENT_MAX_BYTES) return AttachText.argumentsTooLong(bytes)
    return null
}
