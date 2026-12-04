package com.mitsinsar.cdb.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val LATE_BUTTON_PROPERTY = "cdb.sample.lateButtonMs"
private const val LATE_BUTTON_TEXT = "Late button"
private const val LATE_BUTTON_TAG = "late-button"
private const val LATE_FIELD_LABEL = "Late field"
private const val LATE_FIELD_TAG = "late-field"
private const val TAPPED_LINE = "cdb-sample: late button tapped"
private val lateTargetsWidth = 130.dp

@Composable
internal fun LateTargets(modifier: Modifier) {
    val delayMs = System.getProperty(LATE_BUTTON_PROPERTY)?.toLongOrNull() ?: return
    var isShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        isShown = true
    }
    if (isShown) LateColumn(modifier)
}

@Composable
private fun LateColumn(modifier: Modifier) {
    var text by remember { mutableStateOf("") }
    Column(modifier.width(lateTargetsWidth)) {
        Button(onClick = { println(TAPPED_LINE) }, modifier = Modifier.testTag(LATE_BUTTON_TAG)) {
            Text(LATE_BUTTON_TEXT)
        }
        TextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(LATE_FIELD_LABEL) },
            singleLine = true,
            modifier = Modifier.testTag(LATE_FIELD_TAG),
        )
    }
}
