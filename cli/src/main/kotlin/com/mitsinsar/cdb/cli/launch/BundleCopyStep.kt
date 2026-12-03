package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.BundleCopy
import com.mitsinsar.cdb.cli.launch.bundle.BundleCopyText
import com.mitsinsar.cdb.cli.launch.bundle.CopyRetention
import com.mitsinsar.cdb.cli.launch.bundle.copyAppFolder
import com.mitsinsar.cdb.cli.launch.bundle.deleteFolder
import com.mitsinsar.cdb.cli.launch.bundle.removeOtherCopies
import java.io.IOException

internal fun copyBundleFor(
    spec: LaunchSpec,
    runningLaunches: RunningLaunches,
    nowMs: Long,
): String? {
    val copy = bundleCopyOf(spec.target) ?: return null
    return try {
        removeOtherCopies(copy, CopyRetention(runningLaunches.copyInUseCheck(), nowMs))
        copyAppFolder(copy)
        null
    } catch (error: IOException) {
        deleteFolder(copy.destination)
        BundleCopyText.couldNotCopy(copy, reasonOf(error))
    }
}

internal fun deleteCopyOf(target: LaunchTarget) {
    bundleCopyOf(target)?.let { copy -> deleteFolder(copy.destination) }
}

private fun bundleCopyOf(target: LaunchTarget): BundleCopy? = (target as? LaunchTarget.Bundle)?.copy
