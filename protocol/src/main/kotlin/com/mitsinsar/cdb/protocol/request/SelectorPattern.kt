package com.mitsinsar.cdb.protocol.request

import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

const val REGEX_MAX_PATTERN_LENGTH = 1_000

fun patternProblem(pattern: String): String? {
    if (pattern.length > REGEX_MAX_PATTERN_LENGTH) {
        return "pattern is longer than $REGEX_MAX_PATTERN_LENGTH characters"
    }
    return try {
        Pattern.compile(pattern)
        null
    } catch (error: PatternSyntaxException) {
        "pattern \"$pattern\" does not compile: ${error.description}"
    } catch (error: StackOverflowError) {
        "pattern is nested too deeply to compile (${error::class.simpleName})"
    }
}
