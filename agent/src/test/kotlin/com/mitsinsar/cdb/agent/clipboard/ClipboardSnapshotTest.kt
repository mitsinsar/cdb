package com.mitsinsar.cdb.agent.clipboard

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Test
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.ByteArrayInputStream
import java.io.InputStream

private const val PLAIN_TEXT = "plain text"
private const val HTML_TEXT = "<b>rich</b>"
private const val STREAM_TEXT = "streamed"
private const val LARGE_LIMIT_BYTES = 1_024L
private const val SMALL_LIMIT_BYTES = 8L
private val htmlFlavor = DataFlavor("text/html;class=java.lang.String")
private val bytesFlavor = DataFlavor("application/x-cdb-bytes;class=\"[B\"")
private val streamFlavor = DataFlavor("application/x-cdb-stream;class=java.io.InputStream")
private val rawBytes = byteArrayOf(1, 2, 3)

class ClipboardSnapshotTest {
    private class FakeContents(
        private val data: Map<DataFlavor, () -> Any>,
    ) : Transferable {
        override fun getTransferDataFlavors(): Array<DataFlavor> = data.keys.toTypedArray()

        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor in data

        override fun getTransferData(flavor: DataFlavor): Any = data.getValue(flavor)()
    }

    private val richContents =
        FakeContents(
            mapOf(
                DataFlavor.stringFlavor to { PLAIN_TEXT },
                htmlFlavor to { HTML_TEXT },
                bytesFlavor to { rawBytes.copyOf() },
            ),
        )

    private fun heldOf(result: SnapshotResult): Transferable = (result as SnapshotResult.Held).contents

    @Test
    fun `holds every flavour of a rich clipboard`() {
        val held = heldOf(snapshotOf(richContents, LARGE_LIMIT_BYTES))

        assertEquals(listOf(DataFlavor.stringFlavor, htmlFlavor, bytesFlavor), held.transferDataFlavors.toList())
        assertEquals(PLAIN_TEXT, held.getTransferData(DataFlavor.stringFlavor))
        assertEquals(HTML_TEXT, held.getTransferData(htmlFlavor))
        assertArrayEquals(rawBytes, held.getTransferData(bytesFlavor) as ByteArray)
    }

    @Test
    fun `refuses a flavour that cannot be read`() {
        val contents =
            FakeContents(
                mapOf(
                    DataFlavor.stringFlavor to { PLAIN_TEXT },
                    htmlFlavor to { error("the owner went away") },
                ),
            )

        val result = snapshotOf(contents, LARGE_LIMIT_BYTES)

        assertEquals(SnapshotResult.Unreadable(htmlFlavor.mimeType), result)
    }

    @Test
    fun `refuses a clipboard over the limit`() {
        val result = snapshotOf(richContents, SMALL_LIMIT_BYTES)

        assertEquals(SnapshotResult.TooLarge(PLAIN_TEXT.length * 2L), result)
    }

    @Test
    fun `restores an empty clipboard as empty text`() {
        val held = heldOf(snapshotOf(contents = null, LARGE_LIMIT_BYTES))

        assertEquals("", held.getTransferData(DataFlavor.stringFlavor))
    }

    @Test
    fun `hands out a fresh stream each time`() {
        val contents =
            FakeContents(mapOf(streamFlavor to { ByteArrayInputStream(STREAM_TEXT.toByteArray()) }))
        val held = heldOf(snapshotOf(contents, LARGE_LIMIT_BYTES))

        val first = held.getTransferData(streamFlavor) as InputStream
        val firstText = first.readBytes().decodeToString()
        val second = held.getTransferData(streamFlavor) as InputStream

        assertNotSame(first, second)
        assertEquals(STREAM_TEXT, firstText)
        assertEquals(STREAM_TEXT, second.readBytes().decodeToString())
    }
}
