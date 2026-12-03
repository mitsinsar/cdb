package com.mitsinsar.cdb.protocol.codec

internal const val KIND_FIELD = "kind"

fun Enum<*>.wireName(): String = name.lowercase()

internal inline fun <reified E : Enum<E>> wireNameOptions(): Map<String, E> =
    enumValues<E>().associateBy { option -> option.wireName() }

internal inline fun <reified E : Enum<E>> FieldReader.enumChoice(
    name: String,
    fallback: E,
): E = choice(name, wireNameOptions(), fallback)

internal inline fun <reified E : Enum<E>> FieldReader.enumChoiceOr(
    name: String,
    unknown: E,
): E = wireNameOptions<E>()[string(name)] ?: unknown

internal inline fun <reified E : Enum<E>> FieldReader.knownEnumChoices(name: String): Set<E> {
    val options = wireNameOptions<E>()
    return stringList(name).mapNotNull { text -> options[text] }.toSet()
}

internal fun <T> FieldReader.choice(
    name: String,
    options: Map<String, T>,
    fallback: T,
): T = optionNamed(name, string(name), options) ?: fallback

private fun <T> FieldReader.optionNamed(
    name: String,
    text: String,
    options: Map<String, T>,
): T? = options[text] ?: null.also { reject(name, "must be one of ${options.keys}, not \"$text\"") }
