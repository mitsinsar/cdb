package com.mitsinsar.cdb.sample

import androidx.compose.runtime.Composable
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dialog
import java.awt.Window.Type as WindowType
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.WindowConstants

private const val OFFSCREEN_PROPERTY = "cdb.sample.offscreen"
internal const val OFFSCREEN_POSITION = -20_000
private const val HIDES_ON_DEACTIVATE_KEY = "Window.hidesOnDeactivate"

internal data class SampleWindowSpec(
    val title: String,
    val size: DpSize,
    val isResizable: Boolean,
    val isVisible: Boolean = true,
)

internal fun isSampleOffscreen(): Boolean = System.getProperty(OFFSCREEN_PROPERTY).toBoolean()

internal fun moveDialogOffscreen(dialog: Dialog) {
    dialog.isUndecorated = true
    dialog.type = WindowType.UTILITY
    dialog.setLocation(OFFSCREEN_POSITION, OFFSCREEN_POSITION)
}

@Composable
internal fun SampleWindow(
    spec: SampleWindowSpec,
    onCloseRequest: () -> Unit,
    content: @Composable FrameWindowScope.() -> Unit,
) {
    if (isSampleOffscreen()) {
        OffscreenWindow(spec, onCloseRequest, content)
    } else {
        Window(
            onCloseRequest = onCloseRequest,
            state = rememberWindowState(size = spec.size),
            visible = spec.isVisible,
            title = spec.title,
            resizable = spec.isResizable,
            content = content,
        )
    }
}

// A utility window that hides on deactivate is ordered out by macOS, so Mission Control never lists it,
// while AWT still reports it as showing. The window type can only be set before the window is displayable.
@Composable
private fun OffscreenWindow(
    spec: SampleWindowSpec,
    onCloseRequest: () -> Unit,
    content: @Composable FrameWindowScope.() -> Unit,
) {
    Window(
        visible = spec.isVisible,
        create = { createOffscreenWindow(spec, onCloseRequest) },
        dispose = ComposeWindow::dispose,
        content = content,
    )
}

private fun createOffscreenWindow(
    spec: SampleWindowSpec,
    onCloseRequest: () -> Unit,
): ComposeWindow =
    ComposeWindow().apply {
        isUndecorated = true
        type = WindowType.UTILITY
        rootPane.putClientProperty(HIDES_ON_DEACTIVATE_KEY, true)
        title = spec.title
        isResizable = spec.isResizable
        // Compose starts composing only once the window is displayable, even when the window stays hidden.
        pack()
        setSize(spec.size.width.value.toInt(), spec.size.height.value.toInt())
        setLocation(OFFSCREEN_POSITION, OFFSCREEN_POSITION)
        defaultCloseOperation = WindowConstants.DO_NOTHING_ON_CLOSE
        addWindowListener(
            object : WindowAdapter() {
                override fun windowClosing(event: WindowEvent) = onCloseRequest()
            },
        )
    }
