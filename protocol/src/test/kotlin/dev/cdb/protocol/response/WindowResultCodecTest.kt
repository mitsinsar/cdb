package dev.cdb.protocol.response

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.WindowKind
import dev.cdb.protocol.window.WindowState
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
}
