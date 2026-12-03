package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.check.CheckFlagValues
import com.mitsinsar.cdb.mcp.tools.cdb.CheckArguments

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
