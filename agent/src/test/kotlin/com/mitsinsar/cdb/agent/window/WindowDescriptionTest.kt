package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Frame

class WindowDescriptionTest {
    @Test
    fun `describes a frame with its bounds scale and states`() {
        val frame = FakeWindowHandle(FakeWindowState(isFocused = true, isResizable = true))

        val described = describeWindows(listOf(frame))

        val expected =
            WindowInfo(
                index = 0,
                title = "cdb sample",
                kind = WindowKind.FRAME,
                bounds = Bounds(x = -20_000.0, y = -20_000.0, width = 900.0, height = 400.0),
                scale = 2.0,
                states = listOf(WindowState.FOCUSED, WindowState.RESIZABLE),
                ownerIndex = null,
            )
        assertEquals(listOf(DescribedWindow(frame, expected)), described)
    }

    @Test
    fun `marks a minimised and a maximised frame`() {
        val minimised = FakeWindowHandle(FakeWindowState(extendedState = Frame.ICONIFIED))
        val maximised = FakeWindowHandle(FakeWindowState(extendedState = Frame.MAXIMIZED_BOTH))

        val states = describeWindows(listOf(minimised, maximised)).map { window -> window.info.states }

        assertEquals(listOf(listOf(WindowState.MINIMISED), listOf(WindowState.MAXIMISED)), states)
    }

    @Test
    fun `describes a modal dialog with its owner's index`() {
        val frame = FakeWindowHandle()
        val dialog =
            FakeWindowHandle(FakeWindowState(title = "Save changes?", kind = WindowKind.DIALOG, isModal = true), frame)

        val info = describeWindows(listOf(frame, dialog))[1].info

        assertEquals(WindowKind.DIALOG, info.kind)
        assertEquals(listOf(WindowState.MODAL), info.states)
        assertEquals(0, info.ownerIndex)
    }

    @Test
    fun `leaves out an owner that is not showing`() {
        val hiddenOwner = FakeWindowHandle(FakeWindowState(isShowing = false))
        val frame = FakeWindowHandle(owner = hiddenOwner)

        val info = describeWindows(listOf(frame)).single().info

        assertEquals(null, info.ownerIndex)
    }

    @Test
    fun `describes a popup as a window`() {
        val popup = FakeWindowHandle(FakeWindowState(title = "", kind = WindowKind.WINDOW))

        val info = describeWindows(listOf(popup)).single().info

        assertEquals(WindowKind.WINDOW, info.kind)
        assertEquals("", info.title)
    }

    @Test
    fun `numbers windows in the order they are showing`() {
        val windows = listOf("first", "second", "third").map { title -> FakeWindowHandle(FakeWindowState(title)) }

        val indexes = describeWindows(windows).map { window -> window.info.index to window.info.title }

        assertEquals(listOf(0 to "first", 1 to "second", 2 to "third"), indexes)
    }

    @Test
    fun `describes a file dialog window with its file dialog facts`() {
        val facts = FileDialogInfo(FileDialogMode.OPEN, directory = "/tmp/", file = null, allowsSeveral = true)
        val fileDialog = FakeWindowHandle(FakeWindowState(title = "Open", kind = WindowKind.DIALOG, fileDialog = facts))

        val info = describeWindows(listOf(fileDialog)).single().info

        assertEquals(facts, info.fileDialog)
    }

    @Test
    fun `leaves file dialog facts empty for an ordinary window`() {
        val frame = FakeWindowHandle()

        val info = describeWindows(listOf(frame)).single().info

        assertEquals(null, info.fileDialog)
    }
}
