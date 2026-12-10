package com.mitsinsar.cdb.agent.input

private const val MAC_ROTATION_PER_STEP = 5
private const val LINUX_ROTATION_PER_STEP = 4
private const val WINDOWS_ROTATION_PER_STEP = 5
private const val DEFAULT_ROTATION_PER_STEP = 1
private const val LINUX_OS_NAME_PREFIX = "Linux"
private const val WINDOWS_OS_NAME_PREFIX = "Windows"

// Compose Desktop scrolls 10 px per wheel notch on macOS and 12.5 px on Linux (measured on 1.5 and 1.12), so a step
// turns five notches on macOS and four on Linux to move about 50 px. On Windows it scrolls a twentieth of the pane's
// height per notch (read from its WindowsWinUIConfig on 1.5 and 1.12), so five notches move a quarter of the pane.
// One notch elsewhere is a guess.
internal fun wheelRotationPerStep(osName: String): Int =
    when {
        isMacOs(osName) -> MAC_ROTATION_PER_STEP
        osName.startsWith(LINUX_OS_NAME_PREFIX) -> LINUX_ROTATION_PER_STEP
        osName.startsWith(WINDOWS_OS_NAME_PREFIX) -> WINDOWS_ROTATION_PER_STEP
        else -> DEFAULT_ROTATION_PER_STEP
    }
