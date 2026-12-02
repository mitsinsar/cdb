package dev.cdb.cli.script

import dev.cdb.cli.step.VARIABLE_NAME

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
    val badName = sources.secretNames.firstOrNull { name -> !VARIABLE_NAME.matches(name) }
    if (badName != null) return ValuesChoice.Refused(VariableText.notAName(SECRET_FLAG, badName))
    val givenTwice = sources.secretNames.firstOrNull { name -> name in sources.vars }
    if (givenTwice != null) return ValuesChoice.Refused(VariableText.varAndSecret(givenTwice))
    val unset = sources.secretNames.firstOrNull { name -> sources.environment(name) == null }
    if (unset != null) return ValuesChoice.Refused(VariableText.secretNotSet(unset))
    val secrets = sources.secretNames.associateWith { name -> sources.environment(name).orEmpty() }
    return ValuesChoice.Chosen(ScriptValues(sources.vars, secrets, sources.environment))
}
