package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.isMacOs

private const val WINDOWS_PREFIX = "windows"
private val MAC_OS_OPEN = listOf("open")
private val WINDOWS_OPEN = listOf("rundll32", "url.dll,FileProtocolHandler")
private val DESKTOP_OPEN = listOf("xdg-open")

internal fun browserCommandFor(
    osName: String,
    url: String,
): List<String> = openerFor(osName) + url

private fun openerFor(osName: String): List<String> {
    if (isMacOs(osName)) return MAC_OS_OPEN
    if (osName.lowercase().startsWith(WINDOWS_PREFIX)) return WINDOWS_OPEN
    return DESKTOP_OPEN
}
