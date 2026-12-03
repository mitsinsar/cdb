package com.mitsinsar.cdb.cli.environment

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.option

internal const val LOCALE_FLAG = "--locale"
internal const val TIME_ZONE_FLAG = "--time-zone"
internal const val SCALE_FLAG = "--scale"
internal const val JVM_ARG_FLAG = "--jvm-arg"

internal class EnvironmentFlags : OptionGroup() {
    private val locale by option(LOCALE_FLAG, help = EnvironmentText.LOCALE_HELP, metavar = "<tag>")
    private val timeZone by option(TIME_ZONE_FLAG, help = EnvironmentText.TIME_ZONE_HELP, metavar = "<id>")
    private val scale by option(SCALE_FLAG, help = EnvironmentText.SCALE_HELP, metavar = "<n>")

    fun given(): GivenEnvironment = GivenEnvironment(locale, timeZone, scale, CLI_ENVIRONMENT_NAMES)
}
