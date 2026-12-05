package com.mitsinsar.cdb.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val MERGED_ROW_PROPERTY = "cdb.sample.mergedRow"
private const val MERGED_ROW_LINE = "cdb-sample: merged row tapped"
private const val MERGED_ROW_TITLE = "From a link"
private const val MERGED_ROW_SUBTITLE = "GitHub, GitLab or any git"
private val mergedRowWidth = 300.dp

@Composable
internal fun MergedRow(modifier: Modifier) {
    if (!System.getProperty(MERGED_ROW_PROPERTY).toBoolean()) return
    Row(
        modifier
            .width(mergedRowWidth)
            .background(Color.White)
            .clickable { println(MERGED_ROW_LINE) }
    ) {
        Text(MERGED_ROW_TITLE)
        Text(MERGED_ROW_SUBTITLE)
    }
}
