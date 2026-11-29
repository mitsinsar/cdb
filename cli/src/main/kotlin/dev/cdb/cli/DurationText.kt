package dev.cdb.cli

import dev.cdb.cli.text.quoted

internal object DurationText {
    fun notADuration(text: String): String =
        "${quoted(text)} is not a duration. Write it as 500ms, 30s or 2m; a bare number means seconds."

    fun tooLong(text: String): String = "${quoted(text)} is too long a duration to count in milliseconds."
}
