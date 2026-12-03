package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.WordPart
import com.mitsinsar.cdb.cli.step.variableText

internal sealed interface StepExpansion {
    data class Expanded(
        val words: List<String>,
        val labelWords: List<String>,
    ) : StepExpansion

    data class Missing(
        val name: String,
    ) : StepExpansion
}

internal fun expandStep(
    parts: List<List<WordPart>>,
    values: ScriptValues,
): StepExpansion {
    val names = variableNamesOf(parts)
    val known = names.mapNotNull { name -> values.valueOf(name)?.let { value -> name to value } }.toMap()
    val missing = names.firstOrNull { name -> name !in known }
    if (missing != null) return StepExpansion.Missing(missing)
    val words = parts.map { word -> word.joinToString("") { part -> valueText(part, known) } }
    val labelWords = parts.map { word -> word.joinToString("") { part -> labelText(part, known) } }
    return StepExpansion.Expanded(words, labelWords)
}

private fun variableNamesOf(parts: List<List<WordPart>>): List<String> =
    parts
        .flatten()
        .filterIsInstance<WordPart.Variable>()
        .map { variable -> variable.name }
        .distinct()

private fun valueText(
    part: WordPart,
    known: Map<String, ScriptValue>,
): String =
    when (part) {
        is WordPart.Text -> part.text
        is WordPart.Variable -> known.getValue(part.name).text
    }

private fun labelText(
    part: WordPart,
    known: Map<String, ScriptValue>,
): String =
    when (part) {
        is WordPart.Text -> part.text
        is WordPart.Variable -> labelOfValue(part.name, known.getValue(part.name))
    }

private fun labelOfValue(
    name: String,
    value: ScriptValue,
): String =
    when (value) {
        is ScriptValue.Secret -> variableText(name)
        is ScriptValue.Plain -> value.text
    }
