package com.mitsinsar.cdb.cli.step

internal const val VARIABLE_START = "\${"
internal const val VARIABLE_END = '}'
internal val VARIABLE_NAME = Regex("[A-Za-z_][A-Za-z0-9_]*")

internal sealed interface WordPart {
    data class Text(
        val text: String,
    ) : WordPart

    data class Variable(
        val name: String,
    ) : WordPart
}

internal sealed interface LineParts {
    data class Split(
        val words: List<List<WordPart>>,
    ) : LineParts
}

internal fun variableText(name: String): String = "$VARIABLE_START$name$VARIABLE_END"
