package com.mitsinsar.cdb.cli.check

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AssertText
import com.mitsinsar.cdb.cli.gesture.TAP_FLAGS

internal data class CheckNames(
    val value: String,
    val valueContains: String,
    val valueRegex: String,
    val enabled: String,
    val disabled: String,
    val focused: String,
    val checked: String,
    val unchecked: String,
    val selected: String,
    val gone: String,
) {
    fun valueAndState(): List<String> =
        listOf(value, valueContains, valueRegex, enabled, disabled, focused, checked, unchecked, selected)

    fun all(): List<String> = valueAndState() + gone
}

internal val CHECK_FLAGS =
    CheckNames(
        "--value",
        "--value-contains",
        "--value-regex",
        "--enabled",
        "--disabled",
        "--focused",
        "--checked",
        "--unchecked",
        "--selected",
        "--gone",
    )

internal data class AssertCheckNames(
    val check: CheckNames,
    val index: String,
)

internal val ASSERT_FLAGS = AssertCheckNames(CHECK_FLAGS, TAP_FLAGS.selector.index)

internal class CheckOptions : OptionGroup() {
    private val value by option(CHECK_FLAGS.value, help = AssertText.VALUE_OPTION_HELP)
    private val valueContains by option(CHECK_FLAGS.valueContains, help = AssertText.VALUE_CONTAINS_OPTION_HELP)
    private val valueRegex by option(CHECK_FLAGS.valueRegex, help = AssertText.VALUE_REGEX_OPTION_HELP)
    private val isEnabled by option(CHECK_FLAGS.enabled, help = AssertText.ENABLED_OPTION_HELP).flag()
    private val isDisabled by option(CHECK_FLAGS.disabled, help = AssertText.DISABLED_OPTION_HELP).flag()
    private val isFocused by option(CHECK_FLAGS.focused, help = AssertText.FOCUSED_OPTION_HELP).flag()
    private val isChecked by option(CHECK_FLAGS.checked, help = AssertText.CHECKED_OPTION_HELP).flag()
    private val isUnchecked by option(CHECK_FLAGS.unchecked, help = AssertText.UNCHECKED_OPTION_HELP).flag()
    private val isSelected by option(CHECK_FLAGS.selected, help = AssertText.SELECTED_OPTION_HELP).flag()

    fun values(): CheckFlagValues =
        CheckFlagValues(
            value,
            valueContains,
            valueRegex,
            isEnabled,
            isDisabled,
            isFocused,
            isChecked,
            isUnchecked,
            isSelected,
        )
}
