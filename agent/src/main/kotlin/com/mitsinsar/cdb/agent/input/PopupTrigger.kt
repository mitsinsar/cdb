package com.mitsinsar.cdb.agent.input

private const val WINDOWS_OS_NAME_PREFIX = "Windows"

internal enum class PopupTrigger { ON_PRESS, ON_RELEASE }

internal fun popupTriggerOf(osName: String): PopupTrigger {
    val isWindows = osName.startsWith(WINDOWS_OS_NAME_PREFIX)
    return if (isWindows) PopupTrigger.ON_RELEASE else PopupTrigger.ON_PRESS
}
