package dev.cdb.cli.mcp

import dev.cdb.cli.check.CheckFlagValues
import dev.cdb.mcp.tools.cdb.CheckArguments

internal fun CheckArguments.asFlagValues(isGone: Boolean = false): CheckFlagValues =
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
        isGone,
    )
