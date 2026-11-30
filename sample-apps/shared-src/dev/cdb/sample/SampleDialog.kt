package dev.cdb.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberWindowState

private const val DIALOG_TITLE = "Dialog"
private val dialogSize = DpSize(300.dp, 200.dp)

@Composable
internal fun SampleDialog(onClose: () -> Unit) {
    val isOffscreen = isSampleOffscreen()
    Window(
        onCloseRequest = onClose,
        state = rememberWindowState(position = windowPosition(isOffscreen), size = dialogSize),
        undecorated = isOffscreen,
        title = DIALOG_TITLE,
    ) {
        Column {
            Text("In dialog")
            Button(onClick = onClose) {
                Text("Close")
            }
        }
    }
}
