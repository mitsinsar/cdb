package com.mitsinsar.cdb.cli.text

internal fun joinedWithAnd(items: List<String>): String {
    if (items.size < 2) return items.joinToString()
    return "${items.dropLast(1).joinToString(", ")} and ${items.last()}"
}

internal fun joinedWithOr(items: List<String>): String {
    if (items.size < 2) return items.joinToString()
    return "${items.dropLast(1).joinToString(", ")} or ${items.last()}"
}
