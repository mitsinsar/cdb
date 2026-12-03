package com.mitsinsar.cdb.cli.text

internal fun interface ValueExample {
    fun of(
        name: String,
        value: String,
    ): String
}

internal val FLAG_EXAMPLE = ValueExample { name, value -> "$name $value" }
