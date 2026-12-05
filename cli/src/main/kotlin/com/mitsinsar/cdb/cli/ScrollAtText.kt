package com.mitsinsar.cdb.cli

internal object ScrollAtText {
    fun conflict(
        atName: String,
        flagName: String,
    ): String = "$atName scrolls what is under a point, so it does not go with $flagName."
}
