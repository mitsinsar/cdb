package com.mitsinsar.cdb.sample

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

private const val SHOW_LATER_DELAY_MS = 1_000L
private const val QUIT_LATER_DELAY_MS = 2_000L
private const val SPIN_DURATION_MS = 1_000
private const val FULL_TURN_DEGREES = 360f
private const val SPINNER_TAG = "spinner"
private val spinnerSize = 24.dp

@Composable
internal fun WaitTargets(
    onOpenDialog: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier) {
        ShowLater()
        HideLabel()
        Button(onClick = onOpenDialog) {
            Text("Open dialog")
        }
        AnimateToggle()
        QuitLater()
    }
}

@Composable
private fun ShowLater() {
    val scope = rememberCoroutineScope()
    var isShown by remember { mutableStateOf(false) }
    Button(onClick = {
        scope.launch {
            delay(SHOW_LATER_DELAY_MS)
            isShown = true
        }
    }) {
        Text("Show later")
    }
    if (isShown) Text("Shown later")
}

@Composable
private fun QuitLater() {
    val scope = rememberCoroutineScope()
    Button(onClick = {
        scope.launch {
            delay(QUIT_LATER_DELAY_MS)
            exitProcess(0)
        }
    }) {
        Text("Quit later")
    }
}

@Composable
private fun HideLabel() {
    var isShown by remember { mutableStateOf(true) }
    Button(onClick = { isShown = false }) {
        Text("Hide label")
    }
    if (isShown) Text("Hide me")
}

@Composable
private fun AnimateToggle() {
    var isAnimating by remember { mutableStateOf(false) }
    Button(onClick = { isAnimating = !isAnimating }) {
        Text("Animate")
    }
    if (isAnimating) SpinningSpinner() else Spinner(Modifier)
}

@Composable
private fun SpinningSpinner() {
    val transition = rememberInfiniteTransition()
    val degrees by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN_DEGREES,
        animationSpec = infiniteRepeatable(tween(SPIN_DURATION_MS, easing = LinearEasing)),
    )
    Spinner(Modifier.rotate(degrees))
}

@Composable
private fun Spinner(modifier: Modifier) {
    Box(modifier.testTag(SPINNER_TAG).size(spinnerSize).background(Color.Blue))
}
