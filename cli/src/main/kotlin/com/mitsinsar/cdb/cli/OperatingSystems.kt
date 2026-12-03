package com.mitsinsar.cdb.cli

private const val MAC_OS_PREFIX = "mac"

internal fun isMacOs(osName: String): Boolean = osName.lowercase().startsWith(MAC_OS_PREFIX)
