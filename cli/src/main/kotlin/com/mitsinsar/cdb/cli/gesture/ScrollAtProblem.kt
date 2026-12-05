package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ScrollAtText

internal fun scrollAtProblem(
    atName: String,
    otherTargetFlags: List<String>,
): String? {
    val flag = otherTargetFlags.firstOrNull() ?: return null
    return ScrollAtText.conflict(atName, flag)
}
