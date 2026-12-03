package com.mitsinsar.cdb.cli.text

internal fun countText(
    count: Int,
    singular: String,
    plural: String,
): String = if (count == 1) "1 $singular" else "$count $plural"
