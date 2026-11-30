package dev.cdb.agent.input

private const val MAC_ROTATION_PER_STEP = 5
private const val DEFAULT_ROTATION_PER_STEP = 1

// Compose Desktop scrolls 10 px per wheel notch on macOS (measured on 1.5 and 1.12) and much further elsewhere,
// so a step turns more notches on macOS to move about the same distance everywhere.
internal fun wheelRotationPerStep(osName: String): Int =
    if (isMacOs(osName)) MAC_ROTATION_PER_STEP else DEFAULT_ROTATION_PER_STEP
