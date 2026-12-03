package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.VARIABLE_NAME

internal sealed interface ScriptValue {
    val text: String

    data class Plain(
        override val text: String,
    ) : ScriptValue

    data class Secret(
        override val text: String,
    ) : ScriptValue
}

internal data class ValueSources(
    val vars: Map<String, String>,
    val secretNames: List<String>,
    val environment: (String) -> String?,
)

internal class ScriptValues(
    private val vars: Map<String, String>,
    val secrets: Map<String, String>,
    private val environment: (String) -> String?,
) {
    fun valueOf(name: String): ScriptValue? {
        vars[name]?.let { text -> return ScriptValue.Plain(text) }
        secrets[name]?.let { text -> return ScriptValue.Secret(text) }
        return environment(name)?.let(ScriptValue::Plain)
    }
}

internal sealed interface ValuesChoice {
    data class Chosen(
        val values: ScriptValues,
    ) : ValuesChoice

    data class Refused(
        val message: String,
    ) : ValuesChoice
}

internal fun chooseScriptValues(sources: ValueSources): ValuesChoice {
    val refusal = secretNamesRefusal(sources)
    if (refusal != null) return ValuesChoice.Refused(refusal)
    val secrets = sources.secretNames.associateWith(sources.environment)
    val unset = secrets.entries.firstOrNull { (_, value) -> value == null }
    if (unset != null) return ValuesChoice.Refused(VariableText.secretNotSet(unset.key))
    val withControl = secrets.entries.firstOrNull { (_, value) -> value.orEmpty().any(Char::isISOControl) }
    if (withControl != null) return ValuesChoice.Refused(VariableText.secretWithControl(withControl.key))
    val setSecrets = secrets.mapValues { (_, value) -> value.orEmpty() }
    return ValuesChoice.Chosen(ScriptValues(sources.vars, setSecrets, sources.environment))
}

private fun secretNamesRefusal(sources: ValueSources): String? {
    val names = sources.secretNames
    val badName = names.firstOrNull { name -> !VARIABLE_NAME.matches(name) }
    if (badName != null) return VariableText.notAName(SECRET_FLAG, badName)
    val repeated = names.firstOrNull { name -> names.count { other -> other == name } > 1 }
    if (repeated != null) return VariableText.givenTwice(SECRET_FLAG, repeated)
    val alsoVar = names.firstOrNull { name -> name in sources.vars }
    if (alsoVar != null) return VariableText.varAndSecret(alsoVar)
    return null
}
