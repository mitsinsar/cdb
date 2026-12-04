package com.mitsinsar.cdb.protocol.window

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.codec.decodeObject
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val dialog =
    WindowInfo(
        index = 1,
        title = "Dialog",
        kind = WindowKind.DIALOG,
        bounds = Bounds(-20000.0, -20000.0, 300.0, 200.0),
        scale = 2.0,
        states = listOf(WindowState.FOCUSED, WindowState.MODAL),
        ownerIndex = 0,
    )

private fun encoded(info: WindowInfo): String = info.toJsonObject().toJsonText()

private fun decode(text: String): DecodeResult<WindowInfo> = decodeObject(text) { reader -> reader.readWindowInfo() }

private const val BOUNDS = """{"x":0,"y":0,"width":300,"height":200}"""

class WindowInfoCodecTest {
    @Test
    fun `round trips a window with an owner`() {
        assertEquals(DecodeResult.Decoded(dialog), decode(encoded(dialog)))
    }

    @Test
    fun `leaves out the owner when there is none`() {
        val text = encoded(dialog.copy(ownerIndex = null))

        assertTrue("owner" !in text, text)
        assertEquals(DecodeResult.Decoded(dialog.copy(ownerIndex = null)), decode(text))
    }

    @Test
    fun `reads an unknown kind and state as unknown`() {
        val text =
            """{"index":1,"title":"Tip","kind":"tooltip","bounds":$BOUNDS,"scale":1,"states":["focused","floating"]}"""

        val expected =
            WindowInfo(
                index = 1,
                title = "Tip",
                kind = WindowKind.UNKNOWN,
                bounds = Bounds(0.0, 0.0, 300.0, 200.0),
                scale = 1.0,
                states = listOf(WindowState.FOCUSED, WindowState.UNKNOWN),
                ownerIndex = null,
            )
        assertEquals(DecodeResult.Decoded(expected), decode(text))
    }

    @Test
    fun `rejects a negative index`() {
        val text = """{"index":-1,"title":"","kind":"frame","bounds":$BOUNDS,"scale":1,"states":[]}"""

        assertTrue((decode(text) as DecodeResult.Rejected).reason.contains("index"))
    }

    @Test
    fun `rejects a negative width`() {
        val bounds = """{"x":0,"y":0,"width":-1,"height":200}"""
        val text = """{"index":0,"title":"","kind":"frame","bounds":$bounds,"scale":1,"states":[]}"""

        assertTrue((decode(text) as DecodeResult.Rejected).reason.contains("width"))
    }

    @Test
    fun `rejects a negative height`() {
        val bounds = """{"x":0,"y":0,"width":300,"height":-1}"""
        val text = """{"index":0,"title":"","kind":"frame","bounds":$bounds,"scale":1,"states":[]}"""

        assertTrue((decode(text) as DecodeResult.Rejected).reason.contains("height"))
    }

    @Test
    fun `rejects a negative owner`() {
        val text = """{"index":1,"title":"","kind":"dialog","bounds":$BOUNDS,"scale":1,"states":[],"owner":-1}"""

        assertTrue((decode(text) as DecodeResult.Rejected).reason.contains("owner"))
    }

    @Test
    fun `round trips the file dialog facts of a window`() {
        val info = dialog.copy(fileDialog = FileDialogInfo(FileDialogMode.SAVE, "/tmp/", "notes.txt", false))

        assertEquals(DecodeResult.Decoded(info), decode(encoded(info)))
    }

    @Test
    fun `omits the file dialog field for an ordinary window`() {
        assertTrue("fileDialog" !in encoded(dialog))
    }

    @Test
    fun `reads a window without the file dialog field as an ordinary window`() {
        val text = """{"index":1,"title":"Dialog","kind":"dialog","bounds":$BOUNDS,"scale":1,"states":[]}"""

        assertEquals(null, (decode(text) as DecodeResult.Decoded).value.fileDialog)
    }

    @Test
    fun `reads an unknown file dialog mode as unknown`() {
        val fileDialog = """{"mode":"browse","allowsSeveral":true}"""
        val window = """"index":1,"title":"D","kind":"dialog","bounds":$BOUNDS,"scale":1,"states":[]"""
        val text = """{$window,"fileDialog":$fileDialog}"""

        val expected = FileDialogInfo(FileDialogMode.UNKNOWN, null, null, true)
        assertEquals(expected, (decode(text) as DecodeResult.Decoded).value.fileDialog)
    }
}
