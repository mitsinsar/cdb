package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.VARIABLE_NAME

internal const val VAR_FLAG = "--var"
internal const val SECRET_FLAG = "--secret"
private const val NAME_VALUE_SEPARATOR = '='

internal sealed interface VarsRead {
    data class Read(
        val values: Map<String, String>,
    ) : VarsRead

    data class Refused(
        val message: String,
    ) : VarsRead
}

internal data class FlagValues(
    val vars: List<String>,
    val secretNames: List<String>,
)

internal fun chooseFlagValues(
    flags: FlagValues,
    environment: (String) -> String?,
): ValuesChoice =
    when (val read = readVars(flags.vars)) {
        is VarsRead.Read -> chooseScriptValues(ValueSources(read.values, flags.secretNames, environment))
        is VarsRead.Refused -> ValuesChoice.Refused(read.message)
    }

internal fun readVars(given: List<String>): VarsRead {
    val values = linkedMapOf<String, String>()
    for (nameAndValue in given) {
        val separator = nameAndValue.indexOf(NAME_VALUE_SEPARATOR)
        if (separator < 0) return VarsRead.Refused(VariableText.varWithoutValue(nameAndValue))
        val name = nameAndValue.substring(0, separator)
        if (!VARIABLE_NAME.matches(name)) return VarsRead.Refused(VariableText.notAName(VAR_FLAG, name))
        if (name in values) return VarsRead.Refused(VariableText.givenTwice(VAR_FLAG, name))
        values[name] = nameAndValue.substring(separator + 1)
    }
    return VarsRead.Read(values.toMap())
}
