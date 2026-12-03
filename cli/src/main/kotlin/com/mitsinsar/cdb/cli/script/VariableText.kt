package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.StepText
import com.mitsinsar.cdb.cli.step.variableText
import com.mitsinsar.cdb.cli.text.quoted

internal object VariableText {
    const val VAR_HELP = "Give the script's \${NAME} the value VALUE. Repeat for more names."
    const val SECRET_HELP =
        "Give the script's \${NAME} the value of the environment variable NAME, and never print it. Repeat for more."

    fun varWithoutValue(given: String): String =
        "$VAR_FLAG needs NAME=VALUE, not ${quoted(given)}. Write $VAR_FLAG $given= for an empty value."

    fun notAName(
        flag: String,
        name: String,
    ): String = "$flag ${quoted(name)} is not a variable name: ${StepText.VARIABLE_NAME_RULE}."

    fun givenTwice(
        flag: String,
        name: String,
    ): String = "$flag $name is given twice; give each name once."

    fun varAndSecret(name: String): String =
        "$name is given as both $VAR_FLAG and $SECRET_FLAG. A secret comes only from the environment, " +
            "so it never shows in the process list or the shell history."

    fun secretWithControl(name: String): String =
        "$SECRET_FLAG $name holds a tab, line break or other control character, which cdb cannot keep out of " +
            "everything it prints. Remove it from the environment variable $name."

    fun secretNotSet(name: String): String =
        "$SECRET_FLAG $name needs the environment variable $name, which is not set."

    fun missing(
        place: String,
        name: String,
    ): String =
        "$place: ${variableText(name)} has no value. Pass $VAR_FLAG $name=… or set the environment variable $name."
}
