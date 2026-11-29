package dev.cdb.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ROW_COUNT = 50
private const val SCROLL_TARGET_INDEX = 39
private const val SCROLL_LATER_DELAY_MS = 1_000L
private val listSize = DpSize(120.dp, 100.dp)

// Scrolling a lazy list only measures it again and composes the new rows inside the measure pass,
// so it changes the tree without a recomposition the recomposers count.
@Composable
internal fun ScrollingList(modifier: Modifier) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column(modifier) {
        Button(onClick = {
            scope.launch {
                delay(SCROLL_LATER_DELAY_MS)
                listState.scrollToItem(SCROLL_TARGET_INDEX)
            }
        }) {
            Text("Scroll later")
        }
        LazyColumn(Modifier.size(listSize), state = listState) {
            items(ROW_COUNT) { index -> Text("Row ${index + 1}") }
        }
    }
}
