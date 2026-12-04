package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowsPrinterTest {
    @Test
    fun `aligns the window lines`() {
        val lines = windowLines(listOf(MAIN_WINDOW, SAVE_DIALOG))

        val expected =
            listOf(
                "0  frame   \"cdb sample\"     -20000,-20000 900x400  scale 2",
                "1  dialog  \"Save changes?\"  120,80 360x160         scale 2  focused modal  owner 0",
            )
        assertEquals(expected, lines)
    }

    @Test
    fun `shows an untitled window as empty quotes`() {
        val lines = windowLines(listOf(MAIN_WINDOW.copy(title = "")))

        assertEquals(listOf("0  frame  \"\"  -20000,-20000 900x400  scale 2"), lines)
    }

    @Test
    fun `lists states in a fixed order and the owner`() {
        val states = listOf(WindowState.MODAL, WindowState.RESIZABLE, WindowState.FOCUSED, WindowState.MINIMISED)

        val lines = windowLines(listOf(SAVE_DIALOG.copy(states = states)))

        val expected =
            "1  dialog  \"Save changes?\"  120,80 360x160  scale 2  minimised focused resizable modal  owner 0"
        assertEquals(listOf(expected), lines)
    }

    @Test
    fun `shows a fractional scale as dump shows numbers`() {
        val lines = windowLines(listOf(MAIN_WINDOW.copy(scale = 1.25)))

        assertEquals(listOf("0  frame  \"cdb sample\"  -20000,-20000 900x400  scale 1.25"), lines)
    }

    @Test
    fun `writes the windows json with a null owner`() {
        val app = samplePortFile(pid = 4812, name = "SampleAppKt")

        val json = WindowsPrinter.json(app, listOf(MAIN_WINDOW)).toJsonText()

        val expected =
            "{\"name\":\"SampleAppKt\",\"pid\":4812,\"windows\":[{\"index\":0,\"title\":\"cdb sample\"," +
                "\"kind\":\"frame\",\"bounds\":{\"x\":-20000,\"y\":-20000,\"width\":900,\"height\":400}," +
                "\"scale\":2,\"states\":[],\"owner\":null,\"fileDialog\":null}]}"
        assertEquals(expected, json)
    }

    @Test
    fun `shows the file dialog mode after the states`() {
        val dialog = FileDialogInfo(FileDialogMode.SAVE, "/tmp", "notes.txt", allowsSeveral = false)

        val lines = windowLines(listOf(SAVE_DIALOG.copy(fileDialog = dialog)))

        val expected = "1  dialog  \"Save changes?\"  120,80 360x160  scale 2  focused modal  file-dialog save  owner 0"
        assertEquals(listOf(expected), lines)
    }

    @Test
    fun `writes the file dialog fields in the windows json`() {
        val app = samplePortFile(pid = 4812, name = "SampleAppKt")
        val dialog = FileDialogInfo(FileDialogMode.OPEN, "/tmp", null, allowsSeveral = true)

        val json = WindowsPrinter.json(app, listOf(SAVE_DIALOG.copy(fileDialog = dialog))).toJsonText()

        val expected =
            "\"fileDialog\":{\"mode\":\"open\",\"directory\":\"/tmp\",\"file\":null,\"allowsSeveral\":true}}]}"
        assertEquals(true, json.endsWith(expected))
    }
}
