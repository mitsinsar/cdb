package com.mitsinsar.cdb.cli.text

import com.mitsinsar.cdb.protocol.text.doubleQuoted
import com.mitsinsar.cdb.protocol.text.escapedForDoubleQuotes

internal fun quoted(text: String): String = doubleQuoted(text)

internal fun escaped(text: String): String = escapedForDoubleQuotes(text)
