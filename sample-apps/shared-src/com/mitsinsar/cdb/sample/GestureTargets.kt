package com.mitsinsar.cdb.sample

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val COLUMN_COUNT = 30
private const val LINE_COUNT = 30
private val targetSize = 40.dp
private val columnWidth = 120.dp
private val linesHeight = 80.dp
private val dragAreaSize = 240.dp
private val dropZoneOffset = 140.dp
private val dropZoneSize = 80.dp
private const val DROP_ZONE_TEXT = "Drop zone"
private const val DROPPED_TEXT = "Dropped"
private const val CROSSED_TEXT = "Crossed"

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GestureTargets(modifier: Modifier) {
    Column(modifier) {
        DoubleClickTarget()
        LongPressTarget()
        ContextMenuArea(items = { listOf(ContextMenuItem("Copy row") {}) }) { Text("Right-click me") }
        HoverTarget()
        LazyRow(Modifier.testTag("columns").width(columnWidth)) {
            items(COLUMN_COUNT) { index -> Text("Column ${index + 1}", maxLines = 1) }
        }
        Column(Modifier.testTag("lines").size(columnWidth, linesHeight).verticalScroll(rememberScrollState())) {
            repeat(LINE_COUNT) { index -> Text("Line ${index + 1}") }
            Box(Modifier.testTag("lines-end").size(targetSize))
        }
        DragAndDrop()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DoubleClickTarget() {
    var count by remember { mutableStateOf(0) }
    Row {
        Box(
            Modifier
                .testTag("double-target")
                .size(targetSize)
                .background(Color.LightGray)
                .combinedClickable(onDoubleClick = { count += 1 }, onClick = {}),
        )
        Text("Double-clicks: $count")
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LongPressTarget() {
    var count by remember { mutableStateOf(0) }
    Row {
        Box(
            Modifier
                .testTag("long-target")
                .size(targetSize)
                .background(Color.Gray)
                .combinedClickable(onLongClick = { count += 1 }, onClick = {}),
        )
        Text("Long presses: $count")
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HoverTarget() {
    TooltipArea(tooltip = { Text("Settings tooltip") }) {
        Box(Modifier.testTag("hover-target").size(targetSize).background(Color.Cyan))
    }
}

@Composable
private fun DragAndDrop() {
    val density = LocalDensity.current
    var cardOffset by remember { mutableStateOf(IntOffset.Zero) }
    var zoneText by remember { mutableStateOf(DROP_ZONE_TEXT) }
    var hasCrossedZone by remember { mutableStateOf(false) }
    val cardSizePx = with(density) { targetSize.toPx() }
    val zoneStartPx = with(density) { dropZoneOffset.toPx() }
    val zoneEndPx = zoneStartPx + with(density) { dropZoneSize.toPx() }
    Box(Modifier.size(dragAreaSize, dropZoneSize)) {
        Box(Modifier.offset(dropZoneOffset, 0.dp).size(dropZoneSize).background(Color.Yellow)) {
            Text(zoneText)
        }
        Box(
            Modifier
                .offset { cardOffset }
                .testTag("card")
                .size(targetSize)
                .background(Color.Magenta)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { hasCrossedZone = false },
                        onDragEnd = {
                            val centre = cardOffset.x + cardSizePx / 2
                            zoneText =
                                when {
                                    centre in zoneStartPx..zoneEndPx -> DROPPED_TEXT
                                    hasCrossedZone -> CROSSED_TEXT
                                    else -> DROP_ZONE_TEXT
                                }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        cardOffset += IntOffset(dragAmount.x.roundToInt(), dragAmount.y.roundToInt())
                        val cardEnd = cardOffset.x + cardSizePx
                        if (cardEnd > zoneStartPx && cardOffset.x < zoneEndPx) hasCrossedZone = true
                    }
                },
        )
    }
}
