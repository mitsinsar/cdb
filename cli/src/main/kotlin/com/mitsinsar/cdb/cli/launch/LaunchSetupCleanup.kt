package com.mitsinsar.cdb.cli.launch

internal fun discardSetupAfter(
    running: RunningLaunch,
    cleanup: Cleanup,
) {
    if (cleanup == Cleanup.KEPT) return
    running.initScript?.let(::deleteInitScript)
    if (cleanup != Cleanup.STILL_RUNNING) deleteCopyOf(running.target)
}
