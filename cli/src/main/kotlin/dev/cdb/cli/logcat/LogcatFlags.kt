package dev.cdb.cli.logcat

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.int
import dev.cdb.cli.DurationText
import dev.cdb.cli.duration.optionalDurationOption
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.request.patternProblem
import dev.cdb.protocol.response.LogLevel

internal const val LOGCAT_POLL_MS = 250L

internal data class LogcatNames(
    val level: String,
    val grep: String,
    val regex: String,
    val uncaught: String,
    val tail: String,
    val follow: String,
    val timeout: String,
)

internal val LOGCAT_FLAGS = LogcatNames("--level", "--grep", "--regex", "--uncaught", "--tail", "--follow", "--timeout")

internal val LEVEL_NAMES: Map<String, LogLevel> =
    (LogLevel.entries - LogLevel.UNKNOWN).associateBy { level -> level.wireName() }

internal data class LogcatFlagValues(
    val level: LogLevel,
    val grep: String?,
    val isRegex: Boolean,
    val isUncaughtOnly: Boolean,
    val tail: Int?,
    val isFollowing: Boolean,
    val timeoutMs: Long?,
)

internal data class FollowPlan(
    val timeoutMs: Long?,
)

internal sealed interface LogcatChoice {
    data class Chosen(
        val query: LogQuery,
        val tail: Int?,
        val follow: FollowPlan?,
    ) : LogcatChoice

    data class Invalid(
        val problem: String,
    ) : LogcatChoice
}

internal class LogcatFlags : OptionGroup() {
    private val level by option(LOGCAT_FLAGS.level, help = LogcatText.LEVEL_HELP)
        .choice(LEVEL_NAMES)
        .default(LogLevel.TRACE)
    private val grep by option(LOGCAT_FLAGS.grep, help = LogcatText.GREP_HELP)
    private val isRegex by option(LOGCAT_FLAGS.regex, help = LogcatText.REGEX_HELP).flag()
    private val isUncaughtOnly by option(LOGCAT_FLAGS.uncaught, help = LogcatText.UNCAUGHT_HELP).flag()
    private val tail by option(LOGCAT_FLAGS.tail, help = LogcatText.TAIL_HELP).int()
    private val isFollowing by option(LOGCAT_FLAGS.follow, help = LogcatText.FOLLOW_HELP).flag()
    private val timeoutMs by optionalDurationOption(
        LOGCAT_FLAGS.timeout,
        LogcatText.timeoutHelp(DurationText.CLI_FORMAT),
    )

    fun values(): LogcatFlagValues =
        LogcatFlagValues(level, grep, isRegex, isUncaughtOnly, tail, isFollowing, timeoutMs)
}

internal fun chooseLogcat(flags: LogcatFlagValues): LogcatChoice {
    val problem = flagProblem(flags)
    if (problem != null) return LogcatChoice.Invalid(problem)
    val query = LogQuery(flags.level, flags.grep, flags.isRegex, flags.isUncaughtOnly)
    val follow = FollowPlan(flags.timeoutMs).takeIf { flags.isFollowing }
    return LogcatChoice.Chosen(query, flags.tail, follow)
}

private fun flagProblem(flags: LogcatFlagValues): String? {
    val pattern = flags.grep?.takeIf { flags.isRegex }
    if (flags.isRegex && pattern == null) return LogcatText.REGEX_NEEDS_GREP
    val problem = pattern?.let(::patternProblem)
    if (problem != null) return LogcatText.invalidPattern(problem)
    if (flags.timeoutMs != null && !flags.isFollowing) return LogcatText.TIMEOUT_NEEDS_FOLLOW
    val tail = flags.tail
    if (tail != null && tail < 0) return LogcatText.negativeTail(tail)
    return null
}
