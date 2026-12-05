package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.LINE_BREAK

internal fun failureText(failure: CommandFailure): String =
    (listOf(failure.message) + failure.diagnosis.lines.map { line -> line.message }).joinToString(LINE_BREAK)
