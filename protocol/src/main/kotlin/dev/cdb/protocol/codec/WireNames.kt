package dev.cdb.protocol.codec

internal fun Enum<*>.wireName(): String = name.lowercase()

internal inline fun <reified E : Enum<E>> wireNameOptions(): Map<String, E> =
    enumValues<E>().associateBy { option -> option.wireName() }

internal inline fun <reified E : Enum<E>> FieldReader.enumChoice(
    name: String,
    fallback: E,
): E = choice(name, wireNameOptions(), fallback)

internal inline fun <reified E : Enum<E>> FieldReader.optionalEnumChoice(
    name: String,
    absent: E,
): E = optionalChoice(name, wireNameOptions(), absent)

internal inline fun <reified E : Enum<E>> FieldReader.enumChoices(name: String): Set<E> =
    choices(name, wireNameOptions())

internal fun <T> FieldReader.choice(
    name: String,
    options: Map<String, T>,
    fallback: T,
): T = optionNamed(name, string(name), options) ?: fallback

internal fun <T> FieldReader.optionalChoice(
    name: String,
    options: Map<String, T>,
    absent: T,
): T {
    val text = optionalString(name) ?: return absent
    return optionNamed(name, text, options) ?: absent
}

internal fun <T> FieldReader.choices(
    name: String,
    options: Map<String, T>,
): Set<T> =
    stringList(name)
        .mapNotNull { text -> options[text] ?: null.also { reject(name, "contains unknown value \"$text\"") } }
        .toSet()

private fun <T> FieldReader.optionNamed(
    name: String,
    text: String,
    options: Map<String, T>,
): T? = options[text] ?: null.also { reject(name, "must be one of ${options.keys}, not \"$text\"") }
