package com.mitsinsar.cdb.cli.step

private val DOUBLE_QUOTE_ESCAPES = setOf(DOUBLE_QUOTE, BACKSLASH, DOLLAR)

internal class LineSplitter(
    private val line: String,
) {
    private val word = WordCollector()
    private var index = 0

    fun split(): LineParts {
        while (index < line.length) {
            val problem = readNext()
            if (problem != null) return problem
        }
        word.endWord()
        return LineParts.Split(word.collected)
    }

    private fun readNext(): LineWords.Unsplittable? {
        val character = line[index]
        if (character == DOUBLE_QUOTE) return readDoubleQuoted()
        if (character == SINGLE_QUOTE) return readSingleQuoted()
        if (character == BACKSLASH) return readEscaped()
        if (isVariableStart()) return readVariable(searchEnd = line.length)
        readPlain(character)
        return null
    }

    private fun readPlain(character: Char) {
        when {
            character in WORD_SEPARATORS -> word.endWord()
            character == COMMENT_START && !word.isInWord -> index = line.length
            else -> word.append(character)
        }
        index += 1
    }

    private fun readDoubleQuoted(): LineWords.Unsplittable? {
        val opening = index
        word.startWord()
        index += 1
        while (index < line.length && line[index] != DOUBLE_QUOTE) {
            val problem = readDoubleQuotedCharacter()
            if (problem != null) return problem
        }
        if (index >= line.length) return unsplittable(opening, SplitProblem.UNCLOSED_DOUBLE_QUOTE)
        index += 1
        return null
    }

    private fun readDoubleQuotedCharacter(): LineWords.Unsplittable? {
        if (isVariableStart()) return readVariable(searchEnd = quotedTextEnd(line, index))
        val next = line.getOrNull(index + 1)
        val isEscape = line[index] == BACKSLASH && next in DOUBLE_QUOTE_ESCAPES
        if (isEscape) index += 1
        word.append(line[index])
        index += 1
        return null
    }

    private fun readSingleQuoted(): LineWords.Unsplittable? {
        val closing = line.indexOf(SINGLE_QUOTE, index + 1)
        if (closing < 0) return unsplittable(index, SplitProblem.UNCLOSED_SINGLE_QUOTE)
        word.appendText(line.subSequence(index + 1, closing))
        index = closing + 1
        return null
    }

    private fun readEscaped(): LineWords.Unsplittable? {
        if (index + 1 >= line.length) return unsplittable(index, SplitProblem.TRAILING_BACKSLASH)
        word.append(line[index + 1])
        index += 2
        return null
    }

    private fun isVariableStart(): Boolean = line.startsWith(VARIABLE_START, index)

    private fun readVariable(searchEnd: Int): LineWords.Unsplittable? {
        val closing = line.indexOf(VARIABLE_END, index + VARIABLE_START.length)
        val isClosed = closing in 0..searchEnd
        if (!isClosed) return LineWords.Unsplittable(index + 1, SplitProblem.UNCLOSED_VARIABLE, VARIABLE_START)
        val name = line.substring(index + VARIABLE_START.length, closing)
        if (!VARIABLE_NAME.matches(name)) {
            return LineWords.Unsplittable(index + 1, SplitProblem.BAD_VARIABLE_NAME, variableText(name))
        }
        word.addVariable(name)
        index = closing + 1
        return null
    }

    private fun unsplittable(
        index: Int,
        problem: SplitProblem,
    ): LineWords.Unsplittable = LineWords.Unsplittable(index + 1, problem, written = line[index].toString())
}

private fun quotedTextEnd(
    line: String,
    from: Int,
): Int {
    val closingQuote = line.indexOf(DOUBLE_QUOTE, from)
    if (closingQuote < 0) return line.length
    return closingQuote
}
