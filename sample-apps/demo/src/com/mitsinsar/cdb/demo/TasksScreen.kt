package com.mitsinsar.cdb.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

private const val TASK_LABEL = "Task"
private const val SEARCH_LABEL = "Search"
private const val ADD_LABEL = "Add"
private val SCREEN_PADDING = 20.dp
private val SECTION_SPACING = 14.dp
private val NEW_TASK_SPACING = 10.dp
private const val DRAFT_FIELD_WEIGHT = 1f

@Composable
internal fun TasksScreen() {
    var taskList by remember { mutableStateOf(TaskList()) }
    var isDark by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    val addDraft = {
        taskList = taskList.add(draft)
        draft = ""
    }
    TasksHooks(taskList.openCount, isDark)
    MaterialTheme(colorScheme = if (isDark) darkColorScheme() else lightColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(SCREEN_PADDING),
                verticalArrangement = Arrangement.spacedBy(SECTION_SPACING),
            ) {
                TasksHeader(taskList.openCount) { isSettingsOpen = true }
                NewTaskRow(draft, { draft = it }, addDraft)
                SearchField(query) { query = it }
                TaskRows(taskList.filter(query)) { id -> taskList = taskList.toggle(id) }
            }
        }
        if (isSettingsOpen) SettingsDialog(isDark, { isDark = it }) { isSettingsOpen = false }
    }
}

@Composable
private fun NewTaskRow(
    draft: String,
    onDraftChange: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(NEW_TASK_SPACING), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            label = { Text(TASK_LABEL) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            modifier = Modifier.weight(DRAFT_FIELD_WEIGHT).onPreviewKeyEvent { event -> addOnEnter(event, onAdd) },
        )
        Button(onClick = onAdd) { Text(ADD_LABEL) }
    }
}

private fun addOnEnter(
    event: KeyEvent,
    onAdd: () -> Unit,
): Boolean {
    if (event.key != Key.Enter || event.type != KeyEventType.KeyDown) return false
    onAdd()
    return true
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(SEARCH_LABEL) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
