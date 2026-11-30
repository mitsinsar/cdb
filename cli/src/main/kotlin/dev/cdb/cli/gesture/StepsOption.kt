package dev.cdb.cli.gesture

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.options.NullableOption
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo

internal const val FEWEST_STEPS = 1

internal fun ParameterHolder.stepsOption(
    name: String,
    help: String,
    mostSteps: Int,
): NullableOption<Int, Int> = option(name, help = help).int().restrictTo(FEWEST_STEPS..mostSteps)
