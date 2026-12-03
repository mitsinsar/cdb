package com.mitsinsar.cdb.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

private const val DIALOG_TITLE = "Dialog"
private val dialogSize = DpSize(300.dp, 200.dp)

@Composable
internal fun SampleDialog(onClose: () -> Unit) {
    SampleWindow(SampleWindowSpec(DIALOG_TITLE, dialogSize, isResizable = true), onCloseRequest = onClose) {
        Column {
            Text("In dialog")
            Button(onClick = onClose) {
                Text("Close")
            }
            IconButton(onClick = {}) {
                Icon(ColorPainter(Color.DarkGray), contentDescription = null)
            }
        }
    }
}
