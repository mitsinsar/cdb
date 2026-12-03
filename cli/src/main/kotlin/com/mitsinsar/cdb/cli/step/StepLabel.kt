package com.mitsinsar.cdb.cli.step

import com.mitsinsar.cdb.cli.APP_FLAG
import com.mitsinsar.cdb.cli.APP_LONG_FLAG

private const val OPTION_START = '-'
private const val WORD_JOINER = " "
private val APP_FLAGS = setOf(APP_FLAG, APP_LONG_FLAG)
private val TEXT_HIDING_COMMANDS = listOf(listOf("type"), listOf("paste"), listOf("clipboard", "set"))
private val CHARACTERS_NEEDING_QUOTES = WORD_SEPARATORS + setOf(DOUBLE_QUOTE, SINGLE_QUOTE, BACKSLASH)

fun stepLabel(words: List<String>): String {
    val hidingCommand = textHidingCommandOf(words)
    if (hidingCommand != null) return StepText.hiddenText(hidingCommand.joinToString(WORD_JOINER))
    return words.joinToString(WORD_JOINER, transform = ::quotedIfNeeded)
}

private fun textHidingCommandOf(words: List<String>): List<String>? {
    val commandWords = commandWordsOf(words)
    return TEXT_HIDING_COMMANDS.firstOrNull { command -> commandWords.take(command.size) == command }
}

private fun commandWordsOf(words: List<String>): List<String> {
    val commandStart = commandIndexOf(words) ?: return emptyList()
    val command = words[commandStart]
    val subcommand = words.drop(commandStart + 1).firstOrNull { word -> !isOption(word) }
    return listOfNotNull(command, subcommand)
}

private fun commandIndexOf(words: List<String>): Int? {
    var index = 0
    while (index < words.size) {
        val word = words[index]
        if (!isOption(word)) return index
        index += if (word in APP_FLAGS) 2 else 1
    }
    return null
}

private fun isOption(word: String): Boolean = word.startsWith(OPTION_START)

private fun quotedIfNeeded(word: String): String {
    if (!needsQuotes(word)) return word
    val escaped = word.replace("$BACKSLASH", "$BACKSLASH$BACKSLASH").replace("$DOUBLE_QUOTE", "$BACKSLASH$DOUBLE_QUOTE")
    return "$DOUBLE_QUOTE$escaped$DOUBLE_QUOTE"
}

private fun needsQuotes(word: String): Boolean =
    word.isEmpty() || word.startsWith(COMMENT_START) || word.any { character -> character in CHARACTERS_NEEDING_QUOTES }
