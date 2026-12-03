package com.mitsinsar.cdb.cli

private const val MAC_OS_PREFIX = "mac"
private const val WINDOWS_PREFIX = "windows"

internal fun isMacOs(osName: String): Boolean = osName.lowercase().startsWith(MAC_OS_PREFIX)

internal fun isWindows(osName: String): Boolean = osName.lowercase().startsWith(WINDOWS_PREFIX)
