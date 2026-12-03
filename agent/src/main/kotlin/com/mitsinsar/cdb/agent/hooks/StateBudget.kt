package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.protocol.response.StateFailure

internal class StateBudget(
    private val limits: StateLimits,
) {
    private var values = 0
    private var characters = 0

    fun enterContainer(depth: Int): StateFailure? {
        if (depth > limits.maxDepth) return StateFailure.TooDeep(limits.maxDepth)
        return chargeValue()
    }

    fun chargeScalar(textLength: Int): StateFailure? = chargeValue() ?: chargeCharacters(textLength)

    fun chargeCharacters(textLength: Int): StateFailure? {
        characters += textLength
        if (characters > limits.maxCharacters) return StateFailure.TooLong(limits.maxCharacters)
        return null
    }

    private fun chargeValue(): StateFailure? {
        values += 1
        if (values > limits.maxValues) return StateFailure.TooLarge(limits.maxValues)
        return null
    }
}
