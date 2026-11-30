package dev.cdb.agent.tree

internal const val REGEX_MAX_READS_PER_LOOKUP = 10_000_000

internal class PatternTooExpensiveException(
    val pattern: String,
) : RuntimeException(null, null, false, false)

private class CountedReads(
    private val text: CharSequence,
    private val countRead: () -> Unit,
) : CharSequence {
    override val length: Int get() = text.length

    override fun get(index: Int): Char {
        countRead()
        return text[index]
    }

    override fun subSequence(
        startIndex: Int,
        endIndex: Int,
    ): CharSequence = text.subSequence(startIndex, endIndex)

    override fun toString(): String = text.toString()
}

internal class PatternSearch(
    private val pattern: Regex,
) {
    private var reads = 0

    fun isFoundIn(name: String): Boolean =
        try {
            pattern.containsMatchIn(CountedReads(name, ::countRead))
        } catch (expectedOverflow: StackOverflowError) {
            false
        }

    private fun countRead() {
        reads += 1
        if (reads > REGEX_MAX_READS_PER_LOOKUP) throw PatternTooExpensiveException(pattern.pattern)
    }
}

internal fun patternTooExpensiveMessage(pattern: String): String =
    "The pattern \"$pattern\" is too expensive: searching the app's elements with it took more than " +
        "$REGEX_MAX_READS_PER_LOOKUP character reads. Simplify it, or anchor it with ^ and \$"
