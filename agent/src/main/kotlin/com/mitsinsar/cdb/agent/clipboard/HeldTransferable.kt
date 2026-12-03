package com.mitsinsar.cdb.agent.clipboard

import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.nio.Buffer

internal sealed interface HeldData {
    fun handOut(): Any

    class StreamBytes(
        private val bytes: ByteArray,
    ) : HeldData {
        override fun handOut(): Any = ByteArrayInputStream(bytes)
    }

    class ReaderText(
        private val text: String,
    ) : HeldData {
        override fun handOut(): Any = StringReader(text)
    }

    class BufferCopy(
        private val buffer: Buffer,
    ) : HeldData {
        override fun handOut(): Any = buffer.duplicate()
    }

    class ByteArrayCopy(
        private val bytes: ByteArray,
    ) : HeldData {
        override fun handOut(): Any = bytes.copyOf()
    }

    class Reference(
        private val value: Any,
    ) : HeldData {
        override fun handOut(): Any = value
    }
}

internal class HeldTransferable(
    private val data: Map<DataFlavor, HeldData>,
) : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = data.keys.toTypedArray()

    override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor in data

    override fun getTransferData(flavor: DataFlavor): Any {
        val held = data[flavor] ?: throw UnsupportedFlavorException(flavor)
        return held.handOut()
    }
}
