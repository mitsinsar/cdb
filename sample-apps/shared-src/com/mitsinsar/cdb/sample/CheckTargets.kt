package com.mitsinsar.cdb.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.Button
import androidx.compose.material.Checkbox
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString

private const val COPIED_LINK = "https://example.com/cdb"

@Composable
internal fun CheckTargets(modifier: Modifier) {
    Column(modifier) {
        RememberRow()
        Button(onClick = {}, enabled = false) { Text("Locked") }
        PickedRow()
        CopyLinkButton()
    }
}

@Composable
private fun RememberRow() {
    var isRemembered by remember { mutableStateOf(false) }
    Row(
        Modifier
            .testTag("remember")
            .toggleable(value = isRemembered, role = Role.Checkbox, onValueChange = { isRemembered = it }),
    ) {
        Checkbox(checked = isRemembered, onCheckedChange = null)
        Text("Remember me")
    }
}

@Composable
private fun PickedRow() {
    Row(Modifier.testTag("picked").selectable(selected = true, onClick = {})) {
        Text("Picked")
    }
}

@Composable
private fun CopyLinkButton() {
    val clipboard = LocalClipboardManager.current
    Button(onClick = { clipboard.setText(AnnotatedString(COPIED_LINK)) }) {
        Text("Copy link")
    }
}
