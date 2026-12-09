package com.mitsinsar.cdb.demo

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

private val LIST_CORNER_RADIUS = 20.dp
private val ROW_HORIZONTAL_PADDING = 16.dp
private val LIST_VERTICAL_PADDING = 6.dp
private val ROW_VERTICAL_PADDING = 6.dp
private val CHECK_BOX_TEXT_GAP = 16.dp

@Composable
internal fun TaskRows(
    tasks: List<Task>,
    onToggle: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(LIST_CORNER_RADIUS),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        LazyColumn(modifier = Modifier.padding(vertical = LIST_VERTICAL_PADDING)) {
            items(tasks) { task -> TaskRow(task) { onToggle(task.id) } }
        }
    }
}

@Composable
private fun TaskRow(
    task: Task,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = task.isDone, role = Role.Checkbox, onValueChange = { onToggle() })
                .padding(horizontal = ROW_HORIZONTAL_PADDING, vertical = ROW_VERTICAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = task.isDone, onCheckedChange = null)
        Text(
            task.title,
            modifier = Modifier.padding(start = CHECK_BOX_TEXT_GAP),
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
            color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
    }
}
