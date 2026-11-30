package dev.cdb.sample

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
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.EventQueue

private const val WINDOW_TITLE = "cdb sample"
private const val HIDDEN_PROPERTY = "cdb.sample.hidden"
private const val OFFSCREEN_PROPERTY = "cdb.sample.offscreen"
internal const val OFFSCREEN_POSITION_DP = -20_000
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
private val searchedLabelOffset = 300.dp
private val searchedLabelWidth = 100.dp

fun runSampleUi() {
    val isHidden = System.getProperty(HIDDEN_PROPERTY).toBoolean()
    val isOffscreen = isSampleOffscreen()
    application {
        var isDialogOpen by remember { mutableStateOf(false) }
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(position = windowPosition(isOffscreen), size = windowSize),
            visible = !isHidden,
            undecorated = isOffscreen,
            title = WINDOW_TITLE,
            resizable = false,
        ) {
            SampleContent(onOpenDialog = { isDialogOpen = true })
            // Compose shows the window from a task it posts to the event queue after composition.
            // Posting the line behind it means a window that should be visible is showing once the line appears.
            LaunchedEffect(Unit) { EventQueue.invokeLater { println(READY_LINE) } }
        }
        if (isDialogOpen) SampleDialog(onClose = { isDialogOpen = false })
    }
}

internal fun isSampleOffscreen(): Boolean = System.getProperty(OFFSCREEN_PROPERTY).toBoolean()

internal fun windowPosition(isOffscreen: Boolean): WindowPosition =
    if (isOffscreen) WindowPosition(OFFSCREEN_POSITION_DP.dp, OFFSCREEN_POSITION_DP.dp) else WindowPosition.PlatformDefault

@Composable
private fun SampleContent(onOpenDialog: () -> Unit) {
    var searchedText by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column {
            Counter()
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
        RedSquare()
        searchedText?.let { query -> SearchedLabel(query) }
    }
}

@Composable
private fun Counter() {
    var count by remember { mutableStateOf(0) }
    Button(onClick = { count += 1 }, modifier = Modifier.testTag("increment")) {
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
