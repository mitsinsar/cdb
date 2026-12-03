package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.response.StateFailure
import java.nio.file.Path
import java.util.Optional

internal sealed interface StateJson {
    data class Converted(
        val json: JsonValue,
    ) : StateJson

    data class OverLimit(
        val failure: StateFailure,
    ) : StateJson
}

internal fun stateJsonOf(
    value: Any?,
    limits: StateLimits,
): StateJson = StateConversion(StateBudget(limits)).convert(value, depth = 0)

private class StateConversion(
    private val budget: StateBudget,
) {
    fun convert(
        value: Any?,
        depth: Int,
    ): StateJson =
        when (value) {
            null -> scalar(JsonNull)
            is Boolean -> scalar(JsonBoolean(value))
            is Number -> scalar(numberJsonOf(value))
            is CharSequence -> scalar(JsonString(value.toString()))
            is Char -> scalar(JsonString(value.toString()))
            is Enum<*> -> scalar(JsonString(value.name))
            else -> convertObject(value, depth)
        }

    private fun convertObject(
        value: Any,
        depth: Int,
    ): StateJson =
        when (value) {
            is Optional<*> -> convert(value.orElse(null), depth)
            is Path -> scalar(JsonString(value.toString()))
            is Map<*, *> -> objectOf(value, depth + 1)
            else -> arrayOrText(value, depth)
        }

    private fun arrayOrText(
        value: Any,
        depth: Int,
    ): StateJson {
        val items = itemsOrNull(value) ?: return scalar(JsonString(value.toString()))
        return arrayOf(items, depth + 1)
    }

    private fun scalar(json: JsonValue): StateJson {
        val characters = (json as? JsonString)?.value?.length ?: 0
        val failure = budget.chargeScalar(characters) ?: return StateJson.Converted(json)
        return StateJson.OverLimit(failure)
    }

    private fun arrayOf(
        items: Sequence<Any?>,
        depth: Int,
    ): StateJson {
        budget.enterContainer(depth)?.let { failure -> return StateJson.OverLimit(failure) }
        val converted = mutableListOf<JsonValue>()
        for (item in items) {
            when (val json = convert(item, depth)) {
                is StateJson.OverLimit -> return json
                is StateJson.Converted -> converted.add(json.json)
            }
        }
        return StateJson.Converted(JsonArray(converted))
    }

    private fun objectOf(
        map: Map<*, *>,
        depth: Int,
    ): StateJson {
        budget.enterContainer(depth)?.let { failure -> return StateJson.OverLimit(failure) }
        val fields = LinkedHashMap<String, JsonValue>()
        for ((key, item) in map) {
            val name = key.toString()
            when (val field = fieldOf(name, item, depth)) {
                is StateJson.OverLimit -> return field
                is StateJson.Converted -> fields[name] = field.json
            }
        }
        return StateJson.Converted(JsonObject(fields))
    }

    private fun fieldOf(
        name: String,
        item: Any?,
        depth: Int,
    ): StateJson {
        budget.chargeCharacters(name.length)?.let { failure -> return StateJson.OverLimit(failure) }
        return convert(item, depth)
    }
}

private fun itemsOrNull(value: Any): Sequence<Any?>? =
    when (value) {
        is Iterable<*> -> value.asSequence()
        is Array<*> -> value.asSequence()
        is BooleanArray -> value.asSequence()
        is ByteArray -> value.asSequence()
        is ShortArray -> value.asSequence()
        is CharArray -> value.asSequence()
        is IntArray -> value.asSequence()
        is LongArray -> value.asSequence()
        is FloatArray -> value.asSequence()
        is DoubleArray -> value.asSequence()
        else -> null
    }
