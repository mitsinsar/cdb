package com.mitsinsar.cdb.demo

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal const val SETTINGS_LABEL = "Settings"
private const val DARK_MODE_LABEL = "Dark mode"
private const val DONE_LABEL = "Done"
private const val LABEL_WEIGHT = 1f
private val SWITCH_END_SPACING = 4.dp

@Composable
internal fun SettingsDialog(
    isDark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    onDone: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(SETTINGS_LABEL) },
        text = { DarkModeRow(isDark, onDarkChange) },
        confirmButton = { TextButton(onClick = onDone) { Text(DONE_LABEL) } },
    )
}

@Composable
private fun DarkModeRow(
    isDark: Boolean,
    onDarkChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(value = isDark, role = Role.Switch, onValueChange = onDarkChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(DARK_MODE_LABEL)
        Spacer(Modifier.weight(LABEL_WEIGHT))
        Switch(checked = isDark, onCheckedChange = null)
        Spacer(Modifier.width(SWITCH_END_SPACING))
    }
}
