package com.mitsinsar.cdb.integration

private const val WINDOWS_OS_NAME_PREFIX = "Windows"

val isWindowsHost: Boolean = System.getProperty("os.name").startsWith(WINDOWS_OS_NAME_PREFIX)
