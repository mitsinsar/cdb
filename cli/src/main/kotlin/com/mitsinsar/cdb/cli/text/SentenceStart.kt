package com.mitsinsar.cdb.cli.text

internal fun sentenceStart(text: String): String = text.replaceFirstChar(Char::uppercaseChar)
