package com.mitsinsar.cdb.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.Checkbox
import androidx.compose.material.RadioButton
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

private const val TOGGLES_PROPERTY = "cdb.sample.toggles"
private const val TOGGLE_LINE_START = "cdb-sample: toggle"
private const val CHECKBOX_LABEL = "Stay signed in"
private const val SWITCH_LABEL = "Wi-Fi"
private const val TRI_STATE_LABEL = "Select all"
private const val SMALL_LABEL = "Small"
private const val LARGE_LABEL = "Large"
private const val CHECKED_NAME = "checked"
private const val UNCHECKED_NAME = "unchecked"
private const val MIXED_NAME = "mixed"
private val togglesWidth = 200.dp

@Composable
internal fun ToggleTargets(modifier: Modifier) {
    if (!System.getProperty(TOGGLES_PROPERTY).toBoolean()) return
    Column(modifier.width(togglesWidth).background(Color.White)) {
        CheckboxRow()
        SwitchRow()
        TriStateRow()
        RadioRow()
    }
}

@Composable
private fun CheckboxRow() {
    var isChecked by remember { mutableStateOf(false) }
    ToggleRow(CHECKBOX_LABEL) {
        Checkbox(
            checked = isChecked,
            onCheckedChange = { value ->
                isChecked = value
                printToggle(CHECKBOX_LABEL, checkedName(value))
            },
        )
    }
}

@Composable
private fun SwitchRow() {
    var isOn by remember { mutableStateOf(true) }
    ToggleRow(SWITCH_LABEL) {
        Switch(
            checked = isOn,
            onCheckedChange = { value ->
                isOn = value
                printToggle(SWITCH_LABEL, checkedName(value))
            },
        )
    }
}

@Composable
private fun TriStateRow() {
    var state by remember { mutableStateOf(ToggleableState.Indeterminate) }
    ToggleRow(TRI_STATE_LABEL) {
        TriStateCheckbox(
            state = state,
            onClick = {
                state = if (state == ToggleableState.On) ToggleableState.Off else ToggleableState.On
                printToggle(TRI_STATE_LABEL, stateName(state))
            },
        )
    }
}

@Composable
private fun RadioRow() {
    var selectedLabel by remember { mutableStateOf<String?>(null) }
    Row {
        listOf(SMALL_LABEL, LARGE_LABEL).forEach { label ->
            ToggleRow(label) {
                RadioButton(
                    selected = selectedLabel == label,
                    onClick = {
                        selectedLabel = label
                        printToggle(label, CHECKED_NAME)
                    },
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    toggle: @Composable () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        toggle()
        Text(label)
    }
}

private fun checkedName(isChecked: Boolean): String = if (isChecked) CHECKED_NAME else UNCHECKED_NAME

private fun stateName(state: ToggleableState): String =
    when (state) {
        ToggleableState.On -> CHECKED_NAME
        ToggleableState.Off -> UNCHECKED_NAME
        ToggleableState.Indeterminate -> MIXED_NAME
    }

private fun printToggle(
    label: String,
    stateName: String,
) {
    println("$TOGGLE_LINE_START $label $stateName")
}
