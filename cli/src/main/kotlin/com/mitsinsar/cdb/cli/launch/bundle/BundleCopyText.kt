package com.mitsinsar.cdb.cli.launch.bundle

internal object BundleCopyText {
    fun needsBundle(flag: String): String =
        "$flag copies a packaged app's folder, so it needs a packaged app to launch."

    fun couldNotCopy(
        copy: BundleCopy,
        reason: String,
    ): String = "Could not copy ${copy.source} to ${copy.destination}: $reason"
}
