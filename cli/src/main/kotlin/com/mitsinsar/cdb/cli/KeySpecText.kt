package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.quoted

internal object KeySpecText {
    const val EMPTY_KEY_SPEC = "A key is empty. Give a key such as enter, or modifiers and a key such as cmd+a."
    private const val NAME_SEPARATOR = ", "

    fun emptyKeyPart(spec: String): String =
        "${quoted(spec)} has an empty part. Join modifiers and one key with +, for example cmd+a."

    fun unknownKey(
        name: String,
        validNames: List<String>,
    ): String = "${quoted(name)} is not a key. Keys: ${validNames.joinToString(NAME_SEPARATOR)}."

    fun unknownModifier(
        name: String,
        validNames: List<String>,
    ): String = "${quoted(name)} is not a modifier. Modifiers: ${validNames.joinToString(NAME_SEPARATOR)}."
}
