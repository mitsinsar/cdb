package com.mitsinsar.cdb.cli.clipboard

internal fun characterCountOf(text: String): Int = text.codePointCount(0, text.length)
