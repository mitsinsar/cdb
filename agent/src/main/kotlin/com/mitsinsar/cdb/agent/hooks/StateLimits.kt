package com.mitsinsar.cdb.agent.hooks

internal data class StateLimits(
    val maxValues: Int,
    val maxDepth: Int,
    val maxCharacters: Int,
)

internal val STATE_LIMITS = StateLimits(maxValues = 10_000, maxDepth = 32, maxCharacters = 1_000_000)
