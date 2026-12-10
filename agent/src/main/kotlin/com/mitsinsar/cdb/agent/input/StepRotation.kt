package com.mitsinsar.cdb.agent.input

private const val MAC_NOTCHES_PER_STEP = 5.0
private const val LINUX_NOTCHES_PER_STEP = 4.0
private const val DEFAULT_NOTCHES_PER_STEP = 1.0
private const val WINDOWS_NOTCHES_PER_PANE = 20.0
private const val WINDOWS_STEP_DISTANCE = 50.0
private const val WINDOWS_NOTCHES_WITHOUT_PANE = 5.0
private const val LINUX_OS_NAME_PREFIX = "Linux"
private const val WINDOWS_OS_NAME_PREFIX = "Windows"

internal fun interface StepRotation {
    fun notchesFor(paneExtent: Double): Double
}

// Compose Desktop scrolls 10 px per wheel notch on macOS and 12.5 px on Linux (measured on 1.5 and 1.12), so a step
// turns five notches on macOS and four on Linux to move about 50 px. On Windows it scrolls a twentieth of the pane's
// height per notch (read from its WindowsWinUIConfig on 1.5 and 1.12), so a step there turns as many notches as move
// 50 px in the pane being scrolled. One notch elsewhere is a guess.
internal fun stepRotationOf(osName: String): StepRotation =
    when {
        isMacOs(osName) -> StepRotation { MAC_NOTCHES_PER_STEP }
        osName.startsWith(LINUX_OS_NAME_PREFIX) -> StepRotation { LINUX_NOTCHES_PER_STEP }
        osName.startsWith(WINDOWS_OS_NAME_PREFIX) -> StepRotation(::windowsNotchesFor)
        else -> StepRotation { DEFAULT_NOTCHES_PER_STEP }
    }

private fun windowsNotchesFor(paneExtent: Double): Double {
    if (paneExtent <= 0.0) return WINDOWS_NOTCHES_WITHOUT_PANE
    return WINDOWS_NOTCHES_PER_PANE * WINDOWS_STEP_DISTANCE / paneExtent
}
