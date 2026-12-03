package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.variableText
import com.mitsinsar.cdb.cli.text.escaped
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText

private const val JSON_QUOTE = "\""
private const val NOT_FOUND = -1

private data class SecretForm(
    val text: String,
    val name: String,
)

private data class SecretMatch(
    val start: Int,
    val end: Int,
    val names: List<String>,
)

internal class SecretRedaction(
    secrets: Map<String, String>,
) {
    private val forms =
        secrets
            .filterValues { value -> value.isNotEmpty() }
            .flatMap { (name, value) -> printedFormsOf(value).map { form -> SecretForm(form, name) } }

    fun redact(text: String): String = replaced(text, joinedMatches(matchesIn(text)))

    fun redactLabel(step: ScriptStep): ScriptStep = step.copy(label = redact(step.label))

    private fun matchesIn(text: String): List<SecretMatch> =
        forms
            .flatMap { form -> matchesOf(form, text) }
            .sortedWith(compareBy<SecretMatch> { match -> match.start }.thenByDescending { match -> match.end })
}

// cdb prints a value raw, quoted for people, or inside JSON (a quoted text inside JSON too), so a secret reaches
// output in any of these forms.
private fun printedFormsOf(value: String): Set<String> =
    setOf(value, escaped(value), jsonEscaped(value), jsonEscaped(escaped(value)))

private fun jsonEscaped(text: String): String = JsonString(text).toJsonText().removeSurrounding(JSON_QUOTE)

private fun matchesOf(
    form: SecretForm,
    text: String,
): List<SecretMatch> =
    generateSequence(text.indexOf(form.text)) { start -> text.indexOf(form.text, start + 1) }
        .takeWhile { start -> start != NOT_FOUND }
        .map { start -> SecretMatch(start, start + form.text.length, listOf(form.name)) }
        .toList()

private fun joinedMatches(sortedMatches: List<SecretMatch>): List<SecretMatch> =
    sortedMatches.fold(emptyList()) { joined, match ->
        val last = joined.lastOrNull()
        if (last == null || match.start >= last.end) return@fold joined + match
        joined.dropLast(1) + joinedWith(last, match)
    }

private fun joinedWith(
    last: SecretMatch,
    match: SecretMatch,
): SecretMatch {
    if (match.end <= last.end) return last
    return SecretMatch(last.start, match.end, (last.names + match.names).distinct())
}

private fun replaced(
    text: String,
    matches: List<SecretMatch>,
): String =
    buildString {
        var shownFrom = 0
        matches.forEach { match ->
            append(text, shownFrom, match.start)
            match.names.forEach { name -> append(variableText(name)) }
            shownFrom = match.end
        }
        append(text, shownFrom, text.length)
    }
