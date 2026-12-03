package com.mitsinsar.cdb.cli.json

internal fun JsonFieldReader.optionalString(name: String): String? {
    if (name !in fieldNames) return null
    return nullableString(name)
}

internal fun JsonFieldReader.optionalStringList(name: String): List<String> {
    if (name !in fieldNames) return emptyList()
    return stringList(name)
}

internal fun JsonFieldReader.optionalBoolean(name: String): Boolean {
    if (name !in fieldNames) return false
    return boolean(name)
}
