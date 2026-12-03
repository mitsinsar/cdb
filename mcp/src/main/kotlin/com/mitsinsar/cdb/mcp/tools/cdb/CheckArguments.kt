package com.mitsinsar.cdb.mcp.tools.cdb

data class CheckArguments(
    val value: String? = null,
    val valueContains: String? = null,
    val valueRegex: String? = null,
    val isEnabled: Boolean = false,
    val isDisabled: Boolean = false,
    val isFocused: Boolean = false,
    val isChecked: Boolean = false,
    val isUnchecked: Boolean = false,
    val isSelected: Boolean = false,
)

internal val checkProperties: List<SchemaProperty> =
    listOf(
        stringProperty(ParameterName.VALUE),
        stringProperty(ParameterName.VALUE_CONTAINS),
        stringProperty(ParameterName.VALUE_REGEX),
        booleanProperty(ParameterName.ENABLED),
        booleanProperty(ParameterName.DISABLED),
        booleanProperty(ParameterName.FOCUSED),
        booleanProperty(ParameterName.CHECKED),
        booleanProperty(ParameterName.UNCHECKED),
        booleanProperty(ParameterName.SELECTED),
    )

internal fun ToolArguments.checks(): CheckArguments =
    CheckArguments(
        value = string(ParameterName.VALUE),
        valueContains = string(ParameterName.VALUE_CONTAINS),
        valueRegex = string(ParameterName.VALUE_REGEX),
        isEnabled = flag(ParameterName.ENABLED),
        isDisabled = flag(ParameterName.DISABLED),
        isFocused = flag(ParameterName.FOCUSED),
        isChecked = flag(ParameterName.CHECKED),
        isUnchecked = flag(ParameterName.UNCHECKED),
        isSelected = flag(ParameterName.SELECTED),
    )
