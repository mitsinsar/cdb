package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.throwableText

internal const val MAX_EXCEPTION_TEXT_LENGTH = 2_000
internal const val EXCEPTION_TEXT_CUT_MARK = "…"

internal fun hookExceptionText(error: Throwable): String {
    val text = throwableText(error)
    if (text.length <= MAX_EXCEPTION_TEXT_LENGTH) return text
    return text.take(MAX_EXCEPTION_TEXT_LENGTH) + EXCEPTION_TEXT_CUT_MARK
}
