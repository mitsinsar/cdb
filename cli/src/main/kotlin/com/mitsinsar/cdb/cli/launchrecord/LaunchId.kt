package com.mitsinsar.cdb.cli.launchrecord

private val LAUNCH_ID_PATTERN = Regex("[A-Za-z0-9][A-Za-z0-9._-]*")

internal fun isLaunchId(text: String): Boolean = LAUNCH_ID_PATTERN.matches(text)
