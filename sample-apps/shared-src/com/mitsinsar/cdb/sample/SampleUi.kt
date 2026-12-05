package com.mitsinsar.cdb.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.application
import java.awt.EventQueue

private const val WINDOW_TITLE = "cdb sample"
private const val HIDDEN_PROPERTY = "cdb.sample.hidden"
private const val IGNORE_CLOSE_PROPERTY = "cdb.sample.ignoreClose"
private const val KEEP_RUNNING_PROPERTY = "cdb.sample.keepRunningWithoutWindow"
private const val PREFILLED_PASSWORD = "hunter2"
private const val READY_LINE = "cdb-sample: ready"
private val windowSize = DpSize(900.dp, 400.dp)
private val iconPainter = ColorPainter(Color.DarkGray)
private val waitTargetsOffset = 300.dp
// Starts a little left of the window's centre, so the list covers the centre with a margin.
private val scrollingListOffset = 440.dp
private val gestureTargetsOffset = 620.dp
// Sits right of the red square and below the scrolling list, which ends 215dp down.
private val checkTargetsOffsetX = 500.dp
private val checkTargetsOffsetY = 220.dp
private val layerTargetsOffset = 770.dp
// Below the layer targets, which end 140dp down.
private val lateTargetsOffsetY = 200.dp
// Drawn over the other targets, on its own background, so a click always reaches the toggles.
private val toggleTargetsOffsetX = 0.dp
private val toggleTargetsOffsetY = 150.dp
// Drawn over the toggles' place, on its own background; a test turns on only one of them, the merged row included.
private val scrollPanelOffsetY = 150.dp
private val searchedLabelOffset = 300.dp
private val searchedLabelWidth = 100.dp

fun runSampleUi() {
    val isHidden = System.getProperty(HIDDEN_PROPERTY).toBoolean()
    val ignoresClose = System.getProperty(IGNORE_CLOSE_PROPERTY).toBoolean()
    val keepsRunning = System.getProperty(KEEP_RUNNING_PROPERTY).toBoolean()
    application {
        var isWindowShown by remember { mutableStateOf(true) }
        var isDialogOpen by remember { mutableStateOf(false) }
        var count by remember { mutableStateOf(0) }
        var lastLink by remember { mutableStateOf<String?>(null) }
        val isVisible = !isHidden && isWindowShown
        SampleWindow(
            spec = SampleWindowSpec(WINDOW_TITLE, windowSize, isResizable = false, isVisible = isVisible),
            onCloseRequest = {
                when {
                    keepsRunning -> isWindowShown = false
                    !ignoresClose -> exitApplication()
                }
            },
        ) {
            SampleContent(count, onIncrement = { count += 1 }, onOpenDialog = { isDialogOpen = true })
            SampleEnvironment()
            SampleHooks(
                SampleHookState(count, isDialogOpen, lastLink),
                SampleHookActions(onOpenDialog = { isDialogOpen = true }, onLink = { link -> lastLink = link }),
            )
            PlainAwtDialog()
            SampleMenuBar()
            // The first frame is drawn on the event queue right after this frame callback; posting the line
            // behind it means the window is showing and drawn once the line appears. A hidden window draws no frame.
            LaunchedEffect(Unit) {
                if (!isHidden) withFrameNanos { }
                EventQueue.invokeLater { println(READY_LINE) }
                EventQueue.invokeLater { openRequestedFileDialog(window) }
                EventQueue.invokeLater { openRequestedFileChooser(window) }
            }
        }
        if (isDialogOpen) SampleDialog(onClose = { isDialogOpen = false })
    }
}

@Composable
private fun SampleContent(
    count: Int,
    onIncrement: () -> Unit,
    onOpenDialog: () -> Unit,
) {
    var searchedText by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column {
            Counter(count, onIncrement)
            SearchField(onSearch = { query -> searchedText = query })
            IconButton(onClick = {}) {
                Icon(iconPainter, contentDescription = "Settings")
            }
            Icon(iconPainter, contentDescription = null, modifier = Modifier.testTag("logo"))
            Box(Modifier.size(40.dp).clickable {})
            PasswordField()
            Button(onClick = {}) {
                Text("Save")
                Text("now")
            }
        }
        WaitTargets(onOpenDialog, Modifier.offset(waitTargetsOffset, 0.dp))
        ScrollingList(Modifier.offset(scrollingListOffset, 0.dp))
        GestureTargets(Modifier.offset(gestureTargetsOffset, 0.dp))
        CheckTargets(Modifier.offset(checkTargetsOffsetX, checkTargetsOffsetY))
        LayerTargets(Modifier.offset(layerTargetsOffset, 0.dp))
        LateTargets(Modifier.offset(layerTargetsOffset, lateTargetsOffsetY))
        RedSquare()
        ToggleTargets(Modifier.offset(toggleTargetsOffsetX, toggleTargetsOffsetY))
        ScrollPanels(Modifier.offset(toggleTargetsOffsetX, scrollPanelOffsetY))
        MergedRow(Modifier.offset(toggleTargetsOffsetX, scrollPanelOffsetY))
        searchedText?.let { query -> SearchedLabel(query) }
    }
}

@Composable
private fun Counter(
    count: Int,
    onIncrement: () -> Unit,
) {
    Button(onClick = onIncrement, modifier = Modifier.testTag("increment")) {
        Text("Increment")
    }
    Text("Count: $count")
}

@Composable
private fun SearchField(onSearch: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    TextField(
        value = query,
        onValueChange = { query = it },
        label = { Text("Search") },
        singleLine = true,
        modifier =
            Modifier.onPreviewKeyEvent { event ->
                val isEnterDown = event.key == Key.Enter && event.type == KeyEventType.KeyDown
                if (isEnterDown) onSearch(query)
                isEnterDown
            },
    )
}

// Kept to one line in the free space below the wait targets, so it never covers the red square.
@Composable
private fun SearchedLabel(query: String) {
    Text(
        "Searched: $query",
        maxLines = 1,
        modifier = Modifier.offset(searchedLabelOffset, searchedLabelOffset).width(searchedLabelWidth),
    )
}

@Composable
private fun PasswordField() {
    var password by remember { mutableStateOf(PREFILLED_PASSWORD) }
    TextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Password") },
        visualTransformation = PasswordVisualTransformation(),
    )
}

@Composable
private fun RedSquare() {
    Box(
        Modifier
            .offset(400.dp, 250.dp)
            .size(100.dp)
            .background(Color(0xFFFF0000)),
    )
}
