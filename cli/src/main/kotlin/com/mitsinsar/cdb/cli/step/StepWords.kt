package com.mitsinsar.cdb.cli.step

internal const val LEADING_WORD = "cdb"
internal const val COMMENT_START = '#'
internal const val DOUBLE_QUOTE = '"'
internal const val SINGLE_QUOTE = '\''
internal const val BACKSLASH = '\\'
internal const val DOLLAR = '$'
internal val WORD_SEPARATORS = setOf(' ', '\t')

internal sealed interface LineWords {
    data class Split(
        val words: List<String>,
    ) : LineWords

    data class Unsplittable(
        val column: Int,
        val problem: SplitProblem,
        val written: String,
    ) : LineWords,
        LineParts
}

internal enum class SplitProblem {
    UNCLOSED_DOUBLE_QUOTE,
    UNCLOSED_SINGLE_QUOTE,
    TRAILING_BACKSLASH,
    UNCLOSED_VARIABLE,
    BAD_VARIABLE_NAME,
}

internal fun splitWords(line: String): LineWords =
    when (val split = splitLineParts(line)) {
        is LineParts.Split -> LineWords.Split(split.words.map(::writtenWord))
        is LineWords.Unsplittable -> split
    }

internal fun splitLineParts(line: String): LineParts =
    when (val split = LineSplitter(line).split()) {
        is LineParts.Split -> LineParts.Split(withoutLeadingWord(split.words))
        is LineWords.Unsplittable -> split
    }

private fun writtenWord(parts: List<WordPart>): String = parts.joinToString("", transform = ::writtenPart)

private fun writtenPart(part: WordPart): String =
    when (part) {
        is WordPart.Text -> part.text
        is WordPart.Variable -> variableText(part.name)
    }

private fun withoutLeadingWord(words: List<List<WordPart>>): List<List<WordPart>> {
    if (words.firstOrNull() != listOf(WordPart.Text(LEADING_WORD))) return words
    return words.drop(1)
}
