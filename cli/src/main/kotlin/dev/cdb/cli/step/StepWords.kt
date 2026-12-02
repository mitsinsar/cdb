package dev.cdb.cli.step

internal const val LEADING_WORD = "cdb"
internal const val COMMENT_START = '#'
internal const val DOUBLE_QUOTE = '"'
internal const val SINGLE_QUOTE = '\''
internal const val BACKSLASH = '\\'
internal val WORD_SEPARATORS = setOf(' ', '\t')
private val DOUBLE_QUOTE_ESCAPES = setOf(DOUBLE_QUOTE, BACKSLASH)

internal sealed interface LineWords {
    data class Split(
        val words: List<String>,
    ) : LineWords

    data class Unsplittable(
        val column: Int,
        val problem: SplitProblem,
    ) : LineWords
}

internal enum class SplitProblem { UNCLOSED_DOUBLE_QUOTE, UNCLOSED_SINGLE_QUOTE, TRAILING_BACKSLASH }

internal fun splitWords(line: String): LineWords =
    when (val split = LineSplitter(line).split()) {
        is LineWords.Split -> LineWords.Split(withoutLeadingWord(split.words))
        is LineWords.Unsplittable -> split
    }

private fun withoutLeadingWord(words: List<String>): List<String> {
    if (words.firstOrNull() != LEADING_WORD) return words
    return words.drop(1)
}

private class LineSplitter(
    private val line: String,
) {
    private val words = mutableListOf<String>()
    private val word = StringBuilder()
    private var isInWord = false
    private var index = 0

    fun split(): LineWords {
        while (index < line.length) {
            val problem = readNext()
            if (problem != null) return problem
        }
        endWord()
        return LineWords.Split(words.toList())
    }

    private fun readNext(): LineWords.Unsplittable? {
        val character = line[index]
        if (character == DOUBLE_QUOTE) return readDoubleQuoted()
        if (character == SINGLE_QUOTE) return readSingleQuoted()
        if (character == BACKSLASH) return readEscaped()
        readPlain(character)
        return null
    }

    private fun readPlain(character: Char) {
        when {
            character in WORD_SEPARATORS -> endWord()
            character == COMMENT_START && !isInWord -> index = line.length
            else -> append(character)
        }
        index += 1
    }

    private fun readDoubleQuoted(): LineWords.Unsplittable? {
        val opening = index
        isInWord = true
        index += 1
        while (index < line.length && line[index] != DOUBLE_QUOTE) readDoubleQuotedCharacter()
        if (index >= line.length) return unsplittable(opening, SplitProblem.UNCLOSED_DOUBLE_QUOTE)
        index += 1
        return null
    }

    private fun readDoubleQuotedCharacter() {
        val next = line.getOrNull(index + 1)
        val isEscape = line[index] == BACKSLASH && next in DOUBLE_QUOTE_ESCAPES
        if (isEscape) index += 1
        append(line[index])
        index += 1
    }

    private fun readSingleQuoted(): LineWords.Unsplittable? {
        val closing = line.indexOf(SINGLE_QUOTE, index + 1)
        if (closing < 0) return unsplittable(index, SplitProblem.UNCLOSED_SINGLE_QUOTE)
        isInWord = true
        word.append(line, index + 1, closing)
        index = closing + 1
        return null
    }

    private fun readEscaped(): LineWords.Unsplittable? {
        if (index + 1 >= line.length) return unsplittable(index, SplitProblem.TRAILING_BACKSLASH)
        append(line[index + 1])
        index += 2
        return null
    }

    private fun append(character: Char) {
        isInWord = true
        word.append(character)
    }

    private fun endWord() {
        if (isInWord) words += word.toString()
        word.clear()
        isInWord = false
    }
}

private fun unsplittable(
    index: Int,
    problem: SplitProblem,
): LineWords.Unsplittable = LineWords.Unsplittable(column = index + 1, problem = problem)
