package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val window =
    WindowInfo(
        index = 0,
        title = "Main",
        kind = WindowKind.FRAME,
        bounds = Bounds(-19_000.0, -19_500.0, 800.0, 600.0),
        scale = 2.0,
        states = listOf(WindowState.FOCUSED, WindowState.RESIZABLE),
        ownerIndex = null,
    )

class WindowResultCodecTest {
    private fun assertRoundTrips(result: CommandResult) {
        val response = Response(id = 3L, outcome = Response.Outcome.Success(result))

        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }

    private fun decodeResult(text: String): DecodeResult<CommandResult> = CommandResultCodec.decode(text)

    @Test
    fun `round trips a window list`() {
        assertRoundTrips(CommandResult.WindowList(listOf(window, window.copy(index = 1, ownerIndex = 0))))
        assertRoundTrips(CommandResult.WindowList(emptyList()))
    }

    @Test
    fun `round trips a changed window`() {
        assertRoundTrips(CommandResult.WindowChanged(window))
    }

    @Test
    fun `round trips a closed and a still open window`() {
        assertRoundTrips(CommandResult.WindowClosed(window, isClosed = true))
        assertRoundTrips(CommandResult.WindowClosed(window, isClosed = false))
    }

    @Test
    fun `round trips a refusal`() {
        WindowRefusal.entries.forEach { reason -> assertRoundTrips(CommandResult.WindowRefused(window, reason)) }
        val encoded = CommandResultCodec.encode(CommandResult.WindowRefused(window, WindowRefusal.NOT_A_FRAME))
        assertTrue(""""reason":"not_a_frame"""" in encoded, encoded)
    }

    @Test
    fun `reads an unknown refusal as unknown`() {
        val text =
            CommandResultCodec
                .encode(CommandResult.WindowRefused(window, WindowRefusal.NOT_FOCUSABLE))
                .replace("not_focusable", "too_shy")

        val expected = CommandResult.WindowRefused(window, WindowRefusal.UNKNOWN)
        assertEquals(DecodeResult.Decoded(expected), decodeResult(text))
    }

    @Test
    fun `round trips a chosen file dialog`() {
        val paths = listOf("/tmp/one.txt", "/tmp/two.txt")

        assertRoundTrips(CommandResult.FileDialogChosen(window, paths, areFilesSet = true))
        assertRoundTrips(CommandResult.FileDialogChosen(window, listOf("/tmp/one.txt"), areFilesSet = false))
    }

    @Test
    fun `round trips a cancelled file dialog`() {
        assertRoundTrips(CommandResult.FileDialogCancelled(window))
    }

    @Test
    fun `round trips the file dialog refusal`() {
        assertRoundTrips(CommandResult.WindowRefused(window, WindowRefusal.FILE_DIALOG))
    }
}
