package dev.cdb.protocol.codec

internal fun Enum<*>.wireName(): String = name.lowercase()

internal inline fun <reified E : Enum<E>> FieldReader.enumChoice(
    name: String,
    fallback: E,
): E = choice(name, enumValues<E>().associateBy { option -> option.wireName() }, fallback)

internal inline fun <reified E : Enum<E>> FieldReader.enumChoices(name: String): Set<E> =
    choices(name, enumValues<E>().associateBy { option -> option.wireName() })

internal fun <T> FieldReader.choice(
    name: String,
    options: Map<String, T>,
    fallback: T,
): T {
    val text = string(name)
    return options[text] ?: fallback.also { reject(name, "must be one of ${options.keys}, not \"$text\"") }
}

internal fun <T> FieldReader.choices(
    name: String,
    options: Map<String, T>,
): Set<T> =
    stringList(name)
        .mapNotNull { text -> options[text] ?: null.also { reject(name, "contains unknown value \"$text\"") } }
        .toSet()
