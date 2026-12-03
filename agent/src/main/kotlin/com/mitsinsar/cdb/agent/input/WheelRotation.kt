package com.mitsinsar.cdb.agent.input

private const val MAC_ROTATION_PER_STEP = 5
private const val DEFAULT_ROTATION_PER_STEP = 1

// Compose Desktop scrolls 10 px per wheel notch on macOS (measured on 1.5 and 1.12), so a step turns five notches
// there to move about 50 px. One notch elsewhere is a guess: the distance per notch has not been measured off macOS.
internal fun wheelRotationPerStep(osName: String): Int =
    if (isMacOs(osName)) MAC_ROTATION_PER_STEP else DEFAULT_ROTATION_PER_STEP
