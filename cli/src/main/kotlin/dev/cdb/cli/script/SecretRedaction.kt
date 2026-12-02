package dev.cdb.cli.script

import dev.cdb.cli.step.variableText

internal class SecretRedaction(
    secrets: Map<String, String>,
) {
    private val longestFirst =
        secrets.filterValues { value -> value.isNotEmpty() }.entries.sortedByDescending { (_, value) -> value.length }

    fun redact(text: String): String =
        longestFirst.fold(text) { redacted, (name, value) -> redacted.replace(value, variableText(name)) }

    fun redactLabel(step: ScriptStep): ScriptStep = step.copy(label = redact(step.label))
}
