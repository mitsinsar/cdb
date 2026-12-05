package com.mitsinsar.cdb.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

private const val SCROLL_PANEL_PROPERTY = "cdb.sample.scrollPanel"
private const val PANEL_ROW_COUNT = 40
private const val DEEP_BUTTON_TEXT = "Deep button"
private const val PANEL_TAG = "scroll-panel"
private const val DEEP_BUTTON_TAG = "deep-button"
private const val NEAR_BUTTON_TEXT = "Near button"
private const val DEEP_BUTTON_LINE = "cdb-sample: deep button tapped"
private val panelWidth = 140.dp
private val panelHeight = 180.dp
private val panelGap = 10.dp
private val nearPanelHeight = 60.dp

@Composable
internal fun ScrollPanels(modifier: Modifier) {
    if (!System.getProperty(SCROLL_PANEL_PROPERTY).toBoolean()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(panelGap)) {
        DeepPanel()
        NearPanel()
    }
}

@Composable
private fun DeepPanel() {
    Column(
        Modifier
            .width(panelWidth)
            .height(panelHeight)
            .background(Color.White)
            .testTag(PANEL_TAG)
            .verticalScroll(rememberScrollState()),
    ) {
        repeat(PANEL_ROW_COUNT) { index -> Text("Panel row ${index + 1}") }
        Button(onClick = { println(DEEP_BUTTON_LINE) }, modifier = Modifier.testTag(DEEP_BUTTON_TAG)) {
            Text(DEEP_BUTTON_TEXT)
        }
    }
}

@Composable
private fun NearPanel() {
    Column(
        Modifier
            .width(panelWidth)
            .height(nearPanelHeight)
            .background(Color.White)
            .verticalScroll(rememberScrollState()),
    ) {
        Button(onClick = {}) { Text(NEAR_BUTTON_TEXT) }
    }
}
