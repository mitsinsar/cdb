package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.REGEX_MAX_READS_PER_LOOKUP

internal fun patternTooExpensiveMessage(pattern: String): String =
    "The pattern \"$pattern\" is too expensive: searching the app's elements with it took more than " +
        "$REGEX_MAX_READS_PER_LOOKUP character reads. Simplify it, or anchor it with ^ and \$"
