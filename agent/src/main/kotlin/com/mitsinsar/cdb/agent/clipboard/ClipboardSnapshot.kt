package com.mitsinsar.cdb.agent.clipboard

import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable

internal const val CLIPBOARD_SNAPSHOT_MAX_BYTES = 64L * 1024 * 1024

internal sealed interface SnapshotResult {
    data class Held(
        val contents: Transferable,
    ) : SnapshotResult

    data class Unreadable(
        val flavor: String,
    ) : SnapshotResult

    data class TooLarge(
        val bytes: Long,
    ) : SnapshotResult
}

internal fun snapshotOf(
    contents: Transferable?,
    maxBytes: Long,
): SnapshotResult {
    val flavors = contents?.transferDataFlavors.orEmpty().toList()
    if (contents == null || flavors.isEmpty()) return SnapshotResult.Held(StringSelection(""))
    return copyFlavors(contents, flavors, maxBytes)
}

private fun copyFlavors(
    contents: Transferable,
    flavors: List<DataFlavor>,
    maxBytes: Long,
): SnapshotResult {
    val held = linkedMapOf<DataFlavor, HeldData>()
    var copiedBytes = 0L
    flavors.forEach { flavor ->
        when (val copy = copyFlavor(contents, flavor, maxBytes - copiedBytes)) {
            FlavorCopy.Unreadable -> {
                return SnapshotResult.Unreadable(flavor.mimeType)
            }

            is FlavorCopy.OverLimit -> {
                return SnapshotResult.TooLarge(copiedBytes + copy.bytes)
            }

            is FlavorCopy.Copied -> {
                held[flavor] = copy.data
                copiedBytes += copy.bytes
            }
        }
    }
    return SnapshotResult.Held(HeldTransferable(held))
}

private fun copyFlavor(
    contents: Transferable,
    flavor: DataFlavor,
    budgetBytes: Long,
): FlavorCopy {
    val data = runCatching { contents.getTransferData(flavor) }.getOrNull() ?: return FlavorCopy.Unreadable
    return runCatching { copyOfData(data, budgetBytes) }.getOrDefault(FlavorCopy.Unreadable)
}
