package dev.cdb.cli.script

import dev.cdb.cli.step.variableText
import dev.cdb.cli.text.escaped
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.toJsonText

private const val JSON_QUOTE = "\""

internal class SecretRedaction(
    secrets: Map<String, String>,
) {
    private val longestFirst =
        secrets
            .filterValues { value -> value.isNotEmpty() }
            .flatMap { (name, value) -> printedFormsOf(value).map { form -> form to name } }
            .sortedByDescending { (form, _) -> form.length }

    fun redact(text: String): String =
        longestFirst.fold(text) { redacted, (form, name) -> redacted.replace(form, variableText(name)) }

    fun redactLabel(step: ScriptStep): ScriptStep = step.copy(label = redact(step.label))
}

// cdb prints a value raw, quoted for people, or inside JSON (a quoted text inside JSON too), so a secret reaches
// output in any of these forms.
private fun printedFormsOf(value: String): Set<String> =
    setOf(value, escaped(value), jsonEscaped(value), jsonEscaped(escaped(value)))

private fun jsonEscaped(text: String): String = JsonString(text).toJsonText().removeSurrounding(JSON_QUOTE)
