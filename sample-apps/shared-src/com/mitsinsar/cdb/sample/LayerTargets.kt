package com.mitsinsar.cdb.sample

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

private const val ACTIONS_MENU_TAG = "actions-menu"
private const val NO_ACTION = "none"
private const val NOT_REMOVED = "Not removed"
private const val KEPT = "Kept"
private val actionItems = listOf("Rename", "Archive")
private val layerTargetsWidth = 130.dp

@Composable
internal fun LayerTargets(modifier: Modifier) {
    var lastAction by remember { mutableStateOf(NO_ACTION) }
    var removal by remember { mutableStateOf(NOT_REMOVED) }
    Column(modifier.width(layerTargetsWidth)) {
        ActionsMenu(onAction = { action -> lastAction = action })
        Text("Last action: $lastAction", maxLines = 1)
        RemoveItem(onOutcome = { outcome -> removal = outcome })
        Text(removal, maxLines = 1)
    }
}

@Composable
private fun ActionsMenu(onAction: (String) -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        Button(onClick = { isExpanded = true }) { Text("Actions") }
        DropdownMenu(isExpanded, onDismissRequest = { isExpanded = false }, Modifier.testTag(ACTIONS_MENU_TAG)) {
            actionItems.forEach { action ->
                DropdownMenuItem(onClick = {
                    onAction(action)
                    isExpanded = false
                }) { Text(action) }
            }
        }
    }
}

@Composable
private fun RemoveItem(onOutcome: (String) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Button(onClick = { isOpen = true }) { Text("Remove item") }
    if (isOpen) {
        RemoveDialog(
            onOutcome = { outcome ->
                onOutcome(outcome)
                isOpen = false
            },
        )
    }
}

@Composable
private fun RemoveDialog(onOutcome: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { onOutcome(KEPT) },
        confirmButton = { Button(onClick = { onOutcome("Removed: $reason") }) { Text("Remove") } },
        dismissButton = { Button(onClick = { onOutcome(KEPT) }) { Text("Keep") } },
        title = { Text("Remove the item?") },
        text = { TextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }) },
        properties = DialogProperties(),
    )
}
