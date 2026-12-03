package com.mitsinsar.cdb.integration

import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.Reader
import java.io.StringReader

private typealias FlavorData = () -> Any

fun savedCopyOf(contents: Transferable?): Transferable {
    val copies = contents?.let(::readableCopiesOf).orEmpty()
    if (copies.isEmpty()) return StringSelection("")
    return SavedClipboard(copies)
}

private class SavedClipboard(
    private val copies: Map<DataFlavor, FlavorData>,
) : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = copies.keys.toTypedArray()

    override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor in copies

    override fun getTransferData(flavor: DataFlavor): Any {
        val copy = copies[flavor] ?: throw UnsupportedFlavorException(flavor)
        return copy()
    }
}

// A flavour the owner cannot hand over is left out: the rest of the developer's clipboard is still put back.
private fun readableCopiesOf(contents: Transferable): Map<DataFlavor, FlavorData> =
    contents.transferDataFlavors
        .mapNotNull { flavor -> copyOfFlavor(contents, flavor)?.let { copy -> flavor to copy } }
        .toMap()

private fun copyOfFlavor(
    contents: Transferable,
    flavor: DataFlavor,
): FlavorData? {
    val data = runCatching { contents.getTransferData(flavor) }.getOrNull() ?: return null
    return runCatching { copyOfData(data) }.getOrNull()
}

private fun copyOfData(data: Any): FlavorData =
    when (data) {
        is InputStream -> streamOf(data.use(InputStream::readBytes))
        is Reader -> readerOf(data.use(Reader::readText))
        is ByteArray -> byteArrayCopyOf(data.copyOf())
        else -> sameValue(data)
    }

private fun streamOf(bytes: ByteArray): FlavorData = { ByteArrayInputStream(bytes) }

private fun readerOf(text: String): FlavorData = { StringReader(text) }

private fun byteArrayCopyOf(bytes: ByteArray): FlavorData = { bytes.copyOf() }

private fun sameValue(data: Any): FlavorData = { data }
