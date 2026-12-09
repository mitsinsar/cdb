package com.mitsinsar.cdb.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
internal fun TasksHeader(
    openCount: Int,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(APP_TITLE, style = MaterialTheme.typography.headlineMedium)
            Text("$openCount open", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        FilledTonalButton(onClick = onOpenSettings, modifier = Modifier.semantics { contentDescription = SETTINGS_LABEL }) {
            Text(SETTINGS_LABEL)
        }
    }
}
