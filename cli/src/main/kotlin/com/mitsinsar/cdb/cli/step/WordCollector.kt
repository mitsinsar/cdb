package com.mitsinsar.cdb.cli.step

internal class WordCollector {
    private val words = mutableListOf<List<WordPart>>()
    private val parts = mutableListOf<WordPart>()
    private val text = StringBuilder()

    var isInWord = false
        private set

    val collected: List<List<WordPart>> get() = words.toList()

    fun startWord() {
        isInWord = true
    }

    fun append(character: Char) {
        isInWord = true
        text.append(character)
    }

    fun appendText(written: CharSequence) {
        isInWord = true
        text.append(written)
    }

    fun addVariable(name: String) {
        isInWord = true
        if (text.isNotEmpty()) parts += WordPart.Text(text.toString())
        text.clear()
        parts += WordPart.Variable(name)
    }

    fun endWord() {
        if (isInWord) words += wordParts()
        parts.clear()
        text.clear()
        isInWord = false
    }

    private fun wordParts(): List<WordPart> {
        if (text.isEmpty() && parts.isNotEmpty()) return parts.toList()
        return parts + WordPart.Text(text.toString())
    }
}
