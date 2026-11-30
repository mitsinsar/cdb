package dev.cdb.agent.tree

internal const val REGEX_MAX_READS_PER_NAME = 100_000

private class ReadBudgetExceeded : RuntimeException(null, null, false, false)

private class CountedReads(
    private val text: CharSequence,
    private val maxReads: Int,
) : CharSequence {
    private var reads = 0

    override val length: Int get() = text.length

    override fun get(index: Int): Char {
        if (++reads > maxReads) throw ReadBudgetExceeded()
        return text[index]
    }

    override fun subSequence(
        startIndex: Int,
        endIndex: Int,
    ): CharSequence = text.subSequence(startIndex, endIndex)

    override fun toString(): String = text.toString()
}

internal fun containsPattern(
    name: String,
    pattern: Regex,
): Boolean =
    try {
        pattern.containsMatchIn(CountedReads(name, REGEX_MAX_READS_PER_NAME))
    } catch (expectedBudgetStop: ReadBudgetExceeded) {
        false
    } catch (expectedOverflow: StackOverflowError) {
        false
    }
